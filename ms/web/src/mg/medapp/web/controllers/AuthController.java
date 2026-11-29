package mg.medapp.web.controllers;

import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.Map;
import mg.framework.ModelAndView;
import mg.framework.MySession;
import mg.framework.annotation.Controller;
import mg.framework.annotation.UrlMapping;
import mg.medapp.common.AppConfig;
import mg.medapp.common.Csrf;
import mg.medapp.common.ServiceClient;
import mg.medapp.common.ServiceException;
import mg.medapp.common.Web;

/** Login/logout : web ne connait aucun mot de passe, il demande a auth-service. La session (user, role, patientId) vit ICI. */
@Controller
public class AuthController {

    @UrlMapping(value = "/login")
    public ModelAndView loginForm(String err, MySession session) {
        ModelAndView mv = Web.view("login");
        mv.setAttribute("csrf", Csrf.token(session));
        if ("lock".equals(err)) mv.setAttribute("message", "Trop de tentatives. Reessayez dans une minute.");
        else if (err != null) mv.setAttribute("message", "Identifiant ou mot de passe incorrect.");
        return mv;
    }

    @UrlMapping(value = "/login", method = "POST")
    public ModelAndView login(String login, String mdp, String csrf, MySession session) {
        if (!Csrf.valid(session, csrf)) return Web.redirect("/login?err=1");
        try {
            Map<String, String> p = new LinkedHashMap<>();
            p.put("login", login);
            p.put("mdp", mdp);
            JsonObject u = ServiceClient.post(AppConfig.urlAuth(), "/api/auth/verify", p).getAsJsonObject();
            String role = u.get("role").getAsString();
            session.add("user", u.get("login").getAsString());
            session.add("role", role);
            if (u.has("patientId")) session.add("patientId", u.get("patientId").getAsLong());
            return Web.redirect("medecin".equals(role) ? "/patients" : "/mon-dossier");
        } catch (ServiceException e) {
            if (e.isUnavailable()) {
                System.err.println("[web] auth-service : " + e.getMessage());
                return Web.error("Le service d'authentification est momentanement indisponible. Reessayez plus tard.");
            }
            return Web.redirect(e.getMessage().startsWith("trop de tentatives") ? "/login?err=lock" : "/login?err=1");
        }
    }

    @UrlMapping(value = "/logout")
    public ModelAndView logout(MySession session) {
        session.remove("user");
        session.remove("role");
        session.remove("patientId");
        session.remove("csrf");
        return Web.redirect("/home");
    }
}
