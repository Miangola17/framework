package mg.medapp.web.controllers;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.ArrayList;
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
import mg.medapp.common.ServiceClient;
import mg.medapp.common.ServiceException;
import mg.medapp.common.Web;

/** Saisie de symptomes (medecin) -> prediction-service. Aucune donnee patient n'est envoyee. */
@Controller
public class PredictionController {

    @UrlMapping(value = "/prediction")
    @Authenticated(roles = {"medecin"})
    public ModelAndView formulaire(MySession session) { return page(null, null, null, session); }

    @UrlMapping(value = "/prediction/analyser", method = "POST")
    @Authenticated(roles = {"medecin"})
    public ModelAndView analyser(String symptomes, String csrf, MySession session) {
        if (!Csrf.valid(session, csrf)) return Web.error("Formulaire expire : rechargez la page.");
        try {
            Map<String, String> p = new LinkedHashMap<>();
            p.put("symptomes", symptomes);
            return page(symptomes, ServiceClient.post(AppConfig.urlPrediction(), "/api/predict", p).getAsJsonObject(), null, session);
        } catch (ServiceException e) {
            if (e.isUnavailable()) {
                System.err.println("[web] " + e.getMessage());
                return Web.error("Le service de prediction est momentanement indisponible.");
            }
            return page(symptomes, null, e.getErrors().isEmpty() ? List.of(e.getMessage()) : e.getErrors(), session);
        }
    }

    private ModelAndView page(String saisie, Object resultat, List<String> errors, MySession session) {
        ModelAndView mv = Web.view("prediction");
        mv.setAttribute("user", session.get("user"));
        mv.setAttribute("role", session.get("role"));
        mv.setAttribute("csrf", Csrf.token(session));
        mv.setAttribute("saisie", saisie == null ? "" : saisie);
        mv.setAttribute("resultat", resultat);
        mv.setAttribute("errors", errors == null ? new ArrayList<String>() : errors);
        List<String> known = new ArrayList<>();
        try {
            JsonArray a = ServiceClient.get(AppConfig.urlPrediction(), "/api/symptoms", null).getAsJsonArray();
            for (JsonElement el : a) known.add(el.getAsString());
        } catch (ServiceException e) {
            System.err.println("[web] liste des symptomes indisponible : " + e.getMessage());
        }
        mv.setAttribute("connus", known);
        return mv;
    }
}
