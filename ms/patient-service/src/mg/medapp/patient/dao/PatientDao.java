package mg.medapp.patient.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import mg.medapp.common.Db;
import mg.medapp.common.Patient;

/** CRUD patient en JDBC (PreparedStatement partout : pas d'injection SQL). */
public class PatientDao {
    private static final String COLS = "id, nom, prenom, date_naissance, sexe, cin, adresse, telephone, groupe_sanguin, allergies, antecedents";

    public List<Patient> findAll() throws SQLException {
        List<Patient> list = new ArrayList<>();
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM patient ORDER BY nom, prenom");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Patient findById(long id) throws SQLException {
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM patient WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public long insert(Patient p) throws SQLException {
        String sql = "INSERT INTO patient (nom, prenom, date_naissance, sexe, cin, adresse, telephone, groupe_sanguin, allergies, antecedents) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fill(ps, p);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getLong(1); }
        }
    }

    /** @return true si un patient a ete modifie. */
    public boolean update(Patient p) throws SQLException {
        String sql = "UPDATE patient SET nom=?, prenom=?, date_naissance=?, sexe=?, cin=?, adresse=?, telephone=?, groupe_sanguin=?, allergies=?, antecedents=? WHERE id=?";
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            fill(ps, p);
            ps.setLong(11, p.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(long id) throws SQLException {
        try (Connection c = Db.get(); PreparedStatement ps = c.prepareStatement("DELETE FROM patient WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    private static void fill(PreparedStatement ps, Patient p) throws SQLException {
        ps.setString(1, p.getNom());
        ps.setString(2, p.getPrenom());
        ps.setString(3, p.getDateNaissance());
        ps.setString(4, p.getSexe());
        ps.setString(5, p.getCin());
        ps.setString(6, p.getAdresse());
        ps.setString(7, p.getTelephone());
        ps.setString(8, p.getGroupeSanguin());
        ps.setString(9, p.getAllergies());
        ps.setString(10, p.getAntecedents());
    }

    private static Patient map(ResultSet rs) throws SQLException {
        Patient p = new Patient();
        p.setId(rs.getLong("id"));
        p.setNom(rs.getString("nom"));
        p.setPrenom(rs.getString("prenom"));
        p.setDateNaissance(rs.getString("date_naissance"));
        p.setSexe(rs.getString("sexe"));
        p.setCin(rs.getString("cin"));
        p.setAdresse(rs.getString("adresse"));
        p.setTelephone(rs.getString("telephone"));
        p.setGroupeSanguin(rs.getString("groupe_sanguin"));
        p.setAllergies(rs.getString("allergies"));
        p.setAntecedents(rs.getString("antecedents"));
        return p;
    }
}
