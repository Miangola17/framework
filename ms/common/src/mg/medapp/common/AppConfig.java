package mg.medapp.common;

import java.io.InputStream;
import java.util.Properties;

/**
 * Configuration. Priorite : -Dmedapp.x.y  >  variable MEDAPP_X_Y  >  medapp.properties (dans le WAR)  >  defaut.
 *
 * Plusieurs WAR peuvent tourner dans le meme Tomcat : les reglages PROPRES a un service (base de donnees...)
 * se lisent avec own() et se surchargent par  -Dmedapp.<service>.db.url  ou  MEDAPP_<SERVICE>_DB_URL
 * (le nom du service est dans medapp.properties : medapp.service=patient).
 */
public final class AppConfig {
    private static final Properties FILE = new Properties();

    static {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream("medapp.properties")) {
            if (in != null) FILE.load(in);
        } catch (Exception e) {
            System.err.println("[AppConfig] medapp.properties illisible : " + e.getMessage());
        }
    }

    private AppConfig() {}

    private static String blankToNull(String v) { return (v == null || v.isBlank()) ? null : v.trim(); }

    private static String env(String key) { return blankToNull(System.getenv(key.toUpperCase().replace('.', '_'))); }

    /** Reglage global (identique pour tous les services d'une meme JVM). */
    public static String get(String key, String def) {
        String v = blankToNull(System.getProperty(key));
        if (v == null) v = env(key);
        if (v == null) v = blankToNull(FILE.getProperty(key));
        return v == null ? def : v;
    }

    public static String service() { return blankToNull(FILE.getProperty("medapp.service")) == null ? "app" : FILE.getProperty("medapp.service").trim(); }

    /** Reglage propre au service courant : key = "db.url" -> medapp.<service>.db.url puis medapp.db.url du fichier. */
    public static String own(String key, String def) {
        String full = "medapp." + service() + "." + key;
        String v = blankToNull(System.getProperty(full));
        if (v == null) v = env(full);
        if (v == null) v = blankToNull(FILE.getProperty("medapp." + key));
        return v == null ? def : v;
    }

    // --- base de donnees (propre a chaque service) ---
    public static String dbUrl()      { return own("db.url", "jdbc:postgresql://localhost:5432/medapp"); }
    public static String dbUser()     { return own("db.user", "medapp"); }
    public static String dbPassword() { return own("db.password", "medapp"); }
    public static int dbPoolSize()    { try { return Integer.parseInt(own("db.pool", "10")); } catch (NumberFormatException e) { return 10; } }

    // --- cle partagee entre services (appels serveur a serveur) ---
    public static String apiKey()     { return get("medapp.api.key", "change-me-please"); }

    // --- adresses des services (vers le repartiteur Apache si on met plusieurs instances) ---
    public static String urlPatient()    { return strip(get("medapp.url.patient", "http://localhost:8082/patient")); }
    public static String urlAuth()       { return strip(get("medapp.url.auth", "http://localhost:8083/auth")); }
    public static String urlPrediction() { return strip(get("medapp.url.prediction", "http://localhost:8084/prediction")); }

    // --- QR / PHP ---
    public static String phpBaseUrl() { return strip(get("medapp.php.base.url", "http://localhost/medapp-php")); }
    public static String qrBaseUrl()  { return strip(get("medapp.qr.base.url", "http://localhost/qrcodes")); }
    public static java.nio.file.Path qrDir() { return java.nio.file.Paths.get(get("medapp.qr.dir", "/var/www/qrcodes")); }

    /** Nom de l'instance (utile pour voir la repartition de charge). */
    public static String instance()   { return get("medapp.instance", "default"); }

    private static String strip(String u) { return u.endsWith("/") ? u.substring(0, u.length() - 1) : u; }
}
