package mg.medapp.patient.controllers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mg.framework.annotation.Controller;
import mg.framework.annotation.RestAPI;
import mg.framework.annotation.UrlMapping;
import mg.medapp.common.AppConfig;
import mg.medapp.common.Patient;
import mg.medapp.common.ServiceKey;
import mg.medapp.common.Web;
import mg.medapp.patient.dao.PatientDao;

/**
 * patient-service : API JSON. Toutes les routes (sauf /api/ping) exigent la cle de service (parametre "key").
 * Erreurs : {"error":"..."} ou {"error":"validation","errors":[...]} (le framework ne pose pas de code HTTP en @RestAPI).
 * Controleur singleton : pas de champ modifiable (le DAO est sans etat).
 */
@Controller
public class PatientApiController {
    private static final List<String> GROUPES = Arrays.asList("", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    private final PatientDao dao = new PatientDao();

    @UrlMapping(value = "/api/ping")
    @RestAPI
    public Object ping() {
        return map("service", "patient", "instance", AppConfig.instance());
    }

    @UrlMapping(value = "/api/patients")
    @RestAPI
    public Object getAll(String key) {
        if (!ServiceKey.ok(key)) return err("cle invalide");
        try { return dao.findAll(); } catch (Exception e) { return fail(e); }
    }

    @UrlMapping(value = "/api/patient")
    @RestAPI
    public Object getOne(String id, String key) {
        if (!ServiceKey.ok(key)) return err("cle invalide");
        try {
            Long pid = Web.parseId(id);
            Patient p = pid == null ? null : dao.findById(pid);
            return p != null ? p : err("patient introuvable");
        } catch (Exception e) { return fail(e); }
    }

    @UrlMapping(value = "/api/patient/create", method = "POST")
    @RestAPI
    public Object create(String nom, String prenom, String dateNaissance, String sexe, String cin, String adresse,
                         String telephone, String groupeSanguin, String allergies, String antecedents, String key) {
        if (!ServiceKey.ok(key)) return err("cle invalide");
        Patient p = build(0, nom, prenom, dateNaissance, sexe, cin, adresse, telephone, groupeSanguin, allergies, antecedents);
        List<String> errors = validate(p);
        if (!errors.isEmpty()) return validation(errors);
        try {
            long id = dao.insert(p);
            // Generation du QR code automatiquement
            try {
                mg.medapp.patient.QrGenerator.generate(id, AppConfig.phpBaseUrl(), AppConfig.qrDir());
            } catch (Exception qrErr) {
                System.err.println("[patient-service] QR generation failed for patient " + id + ": " + qrErr.getMessage());
            }
            return map("id", id);
        } catch (Exception e) { return fail(e); }
    }

    @UrlMapping(value = "/api/patient/update", method = "POST")
    @RestAPI
    public Object update(String id, String nom, String prenom, String dateNaissance, String sexe, String cin, String adresse,
                         String telephone, String groupeSanguin, String allergies, String antecedents, String key) {
        if (!ServiceKey.ok(key)) return err("cle invalide");
        Long pid = Web.parseId(id);
        if (pid == null) return err("id invalide");
        Patient p = build(pid, nom, prenom, dateNaissance, sexe, cin, adresse, telephone, groupeSanguin, allergies, antecedents);
        List<String> errors = validate(p);
        if (!errors.isEmpty()) return validation(errors);
        try { return dao.update(p) ? map("id", pid) : err("patient introuvable"); } catch (Exception e) { return fail(e); }
    }

    @UrlMapping(value = "/api/patient/delete", method = "POST")
    @RestAPI
    public Object delete(String id, String key) {
        if (!ServiceKey.ok(key)) return err("cle invalide");
        Long pid = Web.parseId(id);
        if (pid == null) return err("id invalide");
        try { return dao.delete(pid) ? map("deleted", true) : err("patient introuvable"); } catch (Exception e) { return fail(e); }
    }

    /** Pour le programme autonome des QR : id + nom seulement (aucune donnee medicale). */
    @UrlMapping(value = "/api/internal/patients")
    @RestAPI
    public Object internalList(String key) {
        if (!ServiceKey.ok(key)) return err("cle invalide");
        try {
            List<Map<String, Object>> out = new ArrayList<>();
            for (Patient p : dao.findAll()) out.add(map("id", p.getId(), "nom", p.getNom(), "prenom", p.getPrenom()));
            return out;
        } catch (Exception e) { return fail(e); }
    }

    /** Pour PHP (scan du QR) : infos d'urgence NON completes (ni CIN, ni adresse, ni telephone, ni antecedents). */
    @UrlMapping(value = "/api/public/patient")
    @RestAPI
    public Object publicInfo(String id, String key) {
        if (!ServiceKey.ok(key)) return err("cle invalide");
        try {
            Long pid = Web.parseId(id);
            Patient p = pid == null ? null : dao.findById(pid);
            if (p == null) return err("patient introuvable");
            return map("id", p.getId(), "nom", p.getNom(), "prenom", p.getPrenom(), "dateNaissance", p.getDateNaissance(),
                       "sexe", p.getSexe(), "groupeSanguin", p.getGroupeSanguin(), "allergies", p.getAllergies());
        } catch (Exception e) { return fail(e); }
    }

    // ---------- utilitaires ----------
    private static Patient build(long id, String nom, String prenom, String dn, String sexe, String cin, String adresse,
                                 String tel, String gs, String allergies, String antecedents) {
        Patient p = new Patient();
        p.setId(id);
        p.setNom(Web.nullIfBlank(nom));
        p.setPrenom(Web.nullIfBlank(prenom));
        p.setDateNaissance(Web.nullIfBlank(dn));
        p.setSexe(Web.blank(sexe) ? "M" : sexe.trim());
        p.setCin(Web.nullIfBlank(cin));
        p.setAdresse(Web.nullIfBlank(adresse));
        p.setTelephone(Web.nullIfBlank(tel));
        p.setGroupeSanguin(Web.nullIfBlank(gs));
        p.setAllergies(Web.nullIfBlank(allergies));
        p.setAntecedents(Web.nullIfBlank(antecedents));
        return p;
    }

    private static List<String> validate(Patient p) {
        List<String> e = new ArrayList<>();
        if (p.getNom() == null) e.add("Nom obligatoire.");
        if (p.getPrenom() == null) e.add("Prenom obligatoire.");
        if (p.getDateNaissance() == null || !p.getDateNaissance().matches("\\d{4}-\\d{2}-\\d{2}"))
            e.add("Date de naissance obligatoire (format AAAA-MM-JJ).");
        if (!"M".equals(p.getSexe()) && !"F".equals(p.getSexe())) e.add("Sexe : M ou F.");
        if (p.getGroupeSanguin() != null && !GROUPES.contains(p.getGroupeSanguin())) e.add("Groupe sanguin invalide.");
        return e;
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    private static Map<String, Object> err(String msg) { return map("error", msg); }

    private static Map<String, Object> validation(List<String> errors) { return map("error", "validation", "errors", errors); }

    private static Map<String, Object> fail(Exception e) {
        e.printStackTrace(); // detail dans les logs du serveur, jamais chez le client
        return err("erreur interne");
    }
}
