package mg.medapp.common;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Petit pool de connexions JDBC (sans dependance). Utilisation inchangee :
 *   try (Connection c = Db.get()) { ... }     // close() REND la connexion au pool
 * Taille max : medapp.db.pool (defaut 10).
 */
public final class Db {
    private static final BlockingQueue<Connection> IDLE = new LinkedBlockingQueue<>();
    private static final Semaphore PERMITS = new Semaphore(AppConfig.dbPoolSize());

    static {
        try { Class.forName("org.postgresql.Driver"); }
        catch (ClassNotFoundException e) { throw new IllegalStateException("Driver PostgreSQL absent de WEB-INF/lib", e); }
    }

    private Db() {}

    public static Connection get() throws SQLException {
        try {
            if (!PERMITS.tryAcquire(5, TimeUnit.SECONDS)) throw new SQLException("Pool de connexions sature");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Interrompu");
        }
        try {
            Connection raw;
            while ((raw = IDLE.poll()) != null) {
                if (isOk(raw)) break;
                closeQuietly(raw);
                raw = null;
            }
            if (raw == null) raw = DriverManager.getConnection(AppConfig.dbUrl(), AppConfig.dbUser(), AppConfig.dbPassword());
            return wrap(raw);
        } catch (SQLException | RuntimeException e) {
            PERMITS.release();
            throw e;
        }
    }

    private static Connection wrap(Connection raw) {
        AtomicBoolean closed = new AtomicBoolean(false);
        return (Connection) Proxy.newProxyInstance(Db.class.getClassLoader(), new Class<?>[]{Connection.class}, (proxy, m, args) -> {
            if (m.getName().equals("close")) {
                if (closed.compareAndSet(false, true)) {
                    try {
                        if (!raw.isClosed()) {
                            if (!raw.getAutoCommit()) { raw.rollback(); raw.setAutoCommit(true); }
                            IDLE.offer(raw);
                        }
                    } finally { PERMITS.release(); }
                }
                return null;
            }
            if (m.getName().equals("isClosed") && closed.get()) return Boolean.TRUE;
            try { return m.invoke(raw, args); }
            catch (InvocationTargetException e) { throw e.getCause(); }
        });
    }

    private static boolean isOk(Connection c) { try { return !c.isClosed() && c.isValid(1); } catch (SQLException e) { return false; } }
    private static void closeQuietly(Connection c) { try { c.close(); } catch (SQLException ignored) { } }
}
