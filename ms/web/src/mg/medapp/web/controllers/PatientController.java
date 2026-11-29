package mg.medapp.web.controllers;

import com.google.gson.Gson;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import mg.framework.ModelAndView;
import mg.framework.MySession;
import mg.framework.annotation.Authenticated;
import mg.framework.annotation.Controller;
import mg.framework.annotation.UrlMapping;
import mg.medapp.common.AppConfig;
import mg.medapp.common.Csrf;
import mg.medapp.common.Patient;
import mg.medapp.common.ServiceClient;
import mg.medapp.common.ServiceException;
import mg.medapp.common.Web;

/**
 * Pages patients (role medecin) et "mon dossier" (role patient). AUCUN acces base : tout passe par patient-service / auth-service.
 * Controleur singleton : pas de champ modifiable (Gson est thread-safe).
 */
@Controller
public class PatientController {
    private static final List<String> GROUPES = Arrays.asList("", "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-");
    private final Gson gson = new Gson();

    // ---------- LISTE ----------
    @UrlMapping(value = "/patients")
    @Authenticated(roles = {"medecin"})
    public ModelAndView liste(MySession session) {
        try {
            Patient[] all = gson.fromJson(ServiceClient.get(AppConfig.urlPatient(), "/api/patients", null), Patient[].class);
            ModelAndView mv = base("patients/liste", session);
            mv.setAttribute("patients", new ArrayList<>(Arrays.asList(all)));
            return mv;
        } catch (ServiceException e) { return fail(e); }
    }

    // ---------- CREATE ----------
    @UrlMapping(value = "/patients/nouveau")
    @Authenticated(roles = {"medecin"})
    public ModelAndView nouveau(MySession session) { return form(new Patient(), null, session, true); }

    @UrlMapping(value = "/patients/creer", method = "POST")
    @Authenticated(roles = {"medecin"})
    public ModelAndView creer(Patient patient, String loginCompte, String mdpCompte, String csrf, MySession session) {
        if (!Csrf.valid(session, csrf)) return Web.error("Formulaire expire : rechargez la page.");
        boolean compte = !Web.blank(loginCompte);
        if (compte && (Web.blank(mdpCompte) || mdpCompte.length() < 6)) {
            return form(patient, new ArrayList<>(List.of("Mot de passe du compte : 6 caracteres minimum.")), session, true);
        }
        long id;
        try {
            id = ServiceClient.post(AppConfig.urlPatient(), "/api/patient/create", toParams(patient)).getAsJsonObject().get("id").getAsLong();
        } catch (ServiceException e) {
            if (e.isUnavailable()) return fail(e);
            return form(patient, errorsOf(e), session, true);
        }
        // Pas de transaction distribuee : si le compte echoue, le patient existe deja -> on le dit et on propose de reessayer sur la fiche.
        if (compte && !createAccount(loginCompte, mdpCompte, id)) return Web.redirect("/patients/fiche?id=" + id + "&info=compte_ko");
        return Web.redirect("/patients/fiche?id=" + id);
    }

    @UrlMapping(value = "/patients/compte", method = "POST")
    @Authenticated(roles = {"medecin"})
    public ModelAndView compte(String id, String login, String mdp, String csrf, MySession session) {
        if (!Csrf.valid(session, csrf)) return Web.error("Formulaire expire : rechargez la page.");
        Long pid = Web.parseId(id);
        if (pid == null) return Web.error("Patient introuvable.");
        boolean ok = createAccount(login, mdp, pid);
        return Web.redirect("/patients/fiche?id=" + pid + (ok ? "&info=compte_ok" : "&info=compte_ko"));
    }

    // ---------- READ ----------
    @UrlMapping(value = "/patients/fiche")
    @Authenticated(roles = {"medecin"})
    public ModelAndView fiche(String id, String info, MySession session) { return ficheView(Web.parseId(id), info, session); }

    @UrlMapping(value = "/mon-dossier")
    @Authenticated(roles = {"patient"})
    public ModelAndView monDossier(MySession session) {
        Object pid = session.get("patientId"); // jamais lu depuis l'URL : un patient ne voit QUE son dossier
        return ficheView(pid == null ? null : Long.valueOf(pid.toString()), null, session);
    }

    private ModelAndView ficheView(Long id, String info, MySession session) {
        if (id == null) return Web.error("Patient introuvable.");
        try {
            Patient p = gson.fromJson(ServiceClient.get(AppConfig.urlPatient(), "/api/patient", map("id", String.valueOf(id))), Patient.class);
            ModelAndView mv = base("patients/fiche", session);
            mv.setAttribute("patient", p);
            mv.setAttribute("info", info);
            mv.setAttribute("qrUrl", AppConfig.qrBaseUrl() + "/" + p.getId() + "/" + p.getId() + "-qrcode.jpeg");
            mv.setAttribute("scanUrl", AppConfig.phpBaseUrl() + "/patient.php?id=" + p.getId());
            return mv;
        } catch (ServiceException e) { return e.isUnavailable() ? fail(e) : Web.error("Patient introuvable."); }
    }

    // ---------- UPDATE ----------
    @UrlMapping(value = "/patients/modifier")
    @Authenticated(roles = {"medecin"})
    public ModelAndView modifier(String id, MySession session) {
        Long pid = Web.parseId(id);
        if (pid == null) return Web.error("Patient introuvable.");
        try {
            Patient p = gson.fromJson(ServiceClient.get(AppConfig.urlPatient(), "/api/patient", map("id", String.valueOf(pid))), Patient.class);
            return form(p, null, session, false);
        } catch (ServiceException e) { return e.isUnavailable() ? fail(e) : Web.error("Patient introuvable."); }
    }

    @UrlMapping(value = "/patients/modifier", method = "POST")
    @Authenticated(roles = {"medecin"})
    public ModelAndView modifierPost(Patient patient, String csrf, MySession session) {
        if (!Csrf.valid(session, csrf)) return Web.error("Formulaire expire : rechargez la page.");
        try {
            Map<String, String> p = toParams(patient);
            p.put("id", String.valueOf(patient.getId()));
            ServiceClient.post(AppConfig.urlPatient(), "/api/patient/update", p);
            return Web.redirect("/patients/fiche?id=" + patient.getId());
        } catch (ServiceException e) {
            if (e.isUnavailable()) return fail(e);
            return form(patient, errorsOf(e), session, false);
        }
    }

    // ---------- DELETE ----------
    @UrlMapping(value = "/patients/supprimer", method = "POST")
    @Authenticated(roles = {"medecin"})
    public ModelAndView supprimer(String id, String csrf, MySession session) {
        if (!Csrf.valid(session, csrf)) return Web.error("Formulaire expire : rechargez la page.");
        Long pid = Web.parseId(id);
        if (pid == null) return Web.error("Patient introuvable.");
        try {
            ServiceClient.post(AppConfig.urlPatient(), "/api/patient/delete", map("id", String.valueOf(pid)));
        } catch (ServiceException e) {
            if (e.isUnavailable()) return fail(e);
            return Web.error("Suppression impossible : " + e.getMessage());
        }
        try { // meilleur effort : supprimer aussi le compte du patient
            ServiceClient.post(AppConfig.urlAuth(), "/api/auth/delete-by-patient", map("patientId", String.valueOf(pid)));
        } catch (ServiceException e) {
            System.err.println("[web] compte du patient " + pid + " non supprime : " + e.getMessage());
        }
        return Web.redirect("/patients");
    }

    // ---------- utilitaires ----------
    private boolean createAccount(String login, String mdp, long patientId) {
        try {
            Map<String, String> p = new LinkedHashMap<>();
            p.put("login", login);
            p.put("mdp", mdp);
            p.put("role", "patient");
            p.put("patientId", String.valueOf(patientId));
            ServiceClient.post(AppConfig.urlAuth(), "/api/auth/create", p);
            return true;
        } catch (ServiceException e) {
            System.err.println("[web] creation de compte refusee : " + e.getMessage());
            return false;
        }
    }

    private ModelAndView base(String view, MySession session) {
        ModelAndView mv = Web.view(view);
        mv.setAttribute("user", session.get("user"));
        mv.setAttribute("role", session.get("role"));
        mv.setAttribute("csrf", Csrf.token(session));
        return mv;
    }

    private ModelAndView form(Patient p, List<String> errors, MySession session, boolean creation) {
        ModelAndView mv = base("patients/form", session);
        mv.setAttribute("patient", p);
        mv.setAttribute("errors", errors == null ? new ArrayList<String>() : errors);
        mv.setAttribute("creation", creation);
        mv.setAttribute("groupes", GROUPES);
        return mv;
    }

    private static List<String> errorsOf(ServiceException e) {
        return e.getErrors().isEmpty() ? new ArrayList<>(List.of(e.getMessage())) : e.getErrors();
    }

    /** Service injoignable : message propre pour l'utilisateur, detail dans les logs. */
    private static ModelAndView fail(ServiceException e) {
        System.err.println("[web] " + e.getMessage());
        return Web.error("Un service est momentanement indisponible. Reessayez dans un instant.");
    }

    private static Map<String, String> map(String k, String v) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put(k, v);
        return m;
    }

    private static Map<String, String> toParams(Patient p) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("nom", p.getNom());
        m.put("prenom", p.getPrenom());
        m.put("dateNaissance", p.getDateNaissance());
        m.put("sexe", p.getSexe());
        m.put("cin", p.getCin());
        m.put("adresse", p.getAdresse());
        m.put("telephone", p.getTelephone());
        m.put("groupeSanguin", p.getGroupeSanguin());
        m.put("allergies", p.getAllergies());
        m.put("antecedents", p.getAntecedents());
        return m;
    }
}
