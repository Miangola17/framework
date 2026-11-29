package mg.medapp.auth.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import mg.medapp.common.Db;

public class UtilisateurDao {

    /** Ligne utilisateur (le hash ne sort jamais du service). */
    public static class Row {
        public long id;
        public String login;
        public String hash;
        public String role;
        public Long patientId;
    }

    public Row findByLogin(String login) throws SQLException {
        String sql = "SELECT id, login, mot_de_passe, role, patient_id FROM utilisateur WHERE login = ?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                Row r = new Row();
                r.id = rs.getLong("id");
                r.login = rs.getString("login");
                r.hash = rs.getString("mot_de_passe");
                r.role = rs.getString("role");
                long pid = rs.getLong("patient_id");
                r.patientId = rs.wasNull() ? null : pid;
                return r;
            }
        }
    }

    /** @return false si le login existe deja. */
    public boolean insert(String login, String hash, String role, Long patientId) throws SQLException {
        String sql = "INSERT INTO utilisateur (login, mot_de_passe, role, patient_id) VALUES (?,?,?,?)";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, login);
            ps.setString(2, hash);
            ps.setString(3, role);
            if (patientId == null) ps.setNull(4, java.sql.Types.BIGINT); else ps.setLong(4, patientId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) return false; // violation d'unicite
            throw e;
        }
    }

    public int deleteByPatient(long patientId) throws SQLException {
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement("DELETE FROM utilisateur WHERE patient_id = ? AND role = 'patient'")) {
            ps.setLong(1, patientId);
            return ps.executeUpdate();
        }
    }
}
