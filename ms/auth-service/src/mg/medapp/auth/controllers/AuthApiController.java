package mg.medapp.auth.controllers;

import java.util.LinkedHashMap;
import java.util.Map;
import mg.framework.annotation.Controller;
import mg.framework.annotation.RestAPI;
import mg.framework.annotation.UrlMapping;
import mg.medapp.auth.dao.UtilisateurDao;
import mg.medapp.common.AppConfig;
import mg.medapp.common.Passwords;
import mg.medapp.common.ServiceKey;
import mg.medapp.common.Web;

/** auth-service : utilisateurs, mots de passe (PBKDF2) et roles. Le hash ne figure dans AUCUNE reponse. */
@Controller
public class AuthApiController {
    private final UtilisateurDao dao = new UtilisateurDao();

    @UrlMapping(value = "/api/ping")
    @RestAPI
    public Object ping() {
        return map("service", "auth", "instance", AppConfig.instance());
    }

    @UrlMapping(value = "/api/auth/verify", method = "POST")
    @RestAPI
    public Object verify(String login, String mdp, String key) {
        if (!ServiceKey.ok(key)) return map("error", "cle invalide");
        String l = login == null ? "" : login.trim().toLowerCase();
        if (LoginGuard.locked(l)) return map("error", "trop de tentatives, reessayez plus tard");
        try {
            UtilisateurDao.Row u = l.isEmpty() ? null : dao.findByLogin(l);
            // meme message si le login n'existe pas ou si le mot de passe est faux
            if (u == null || Web.blank(mdp) || !Passwords.verify(mdp, u.hash)) {
                LoginGuard.failure(l);
                return map("error", "identifiants invalides");
            }
            LoginGuard.success(l);
            return map("login", u.login, "role", u.role, "patientId", u.patientId);
        } catch (Exception e) {
            e.printStackTrace();
            return map("error", "erreur interne");
        }
    }

    @UrlMapping(value = "/api/auth/create", method = "POST")
    @RestAPI
    public Object create(String login, String mdp, String role, String patientId, String key) {
        if (!ServiceKey.ok(key)) return map("error", "cle invalide");
        String l = login == null ? "" : login.trim().toLowerCase();
        Long pid = Web.parseId(patientId);
        if (!l.matches("[a-z0-9._-]{3,50}")) return map("error", "login invalide (3-50 car. : a-z 0-9 . _ -)");
        if (mdp == null || mdp.length() < 6) return map("error", "mot de passe : 6 caracteres minimum");
        if (!"medecin".equals(role) && !"patient".equals(role)) return map("error", "role invalide");
        if ("patient".equals(role) && pid == null) return map("error", "patientId obligatoire pour un compte patient");
        try {
            boolean ok = dao.insert(l, Passwords.hash(mdp), role, "patient".equals(role) ? pid : null);
            return ok ? map("created", true) : map("error", "login deja utilise");
        } catch (Exception e) {
            e.printStackTrace();
            return map("error", "erreur interne");
        }
    }

    /** Appele par web apres la suppression d'un patient. */
    @UrlMapping(value = "/api/auth/delete-by-patient", method = "POST")
    @RestAPI
    public Object deleteByPatient(String patientId, String key) {
        if (!ServiceKey.ok(key)) return map("error", "cle invalide");
        Long pid = Web.parseId(patientId);
        if (pid == null) return map("error", "patientId invalide");
        try {
            return map("deleted", dao.deleteByPatient(pid));
        } catch (Exception e) {
            e.printStackTrace();
            return map("error", "erreur interne");
        }
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }
}
