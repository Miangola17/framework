package mg.medapp.prediction.controllers;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import mg.framework.annotation.Controller;
import mg.framework.annotation.RestAPI;
import mg.framework.annotation.UrlMapping;
import mg.medapp.common.AppConfig;
import mg.medapp.common.ServiceKey;
import mg.medapp.prediction.Predictor;
import mg.medapp.prediction.PredictorFactory;

/** prediction-service : symptomes -> classification. Aucune donnee patient n'arrive ici (juste une liste de symptomes). */
@Controller
public class PredictionApiController {
    private final Predictor predictor = PredictorFactory.create(); // sans etat -> sur en singleton

    @UrlMapping(value = "/api/ping")
    @RestAPI
    public Object ping() {
        return map("service", "prediction", "instance", AppConfig.instance());
    }

    @UrlMapping(value = "/api/symptoms")
    @RestAPI
    public Object symptoms(String key) {
        if (!ServiceKey.ok(key)) return map("error", "cle invalide");
        return predictor.knownSymptoms();
    }

    /** symptomes = liste separee par des virgules, ex : "fievre, toux, maux de tete". */
    @UrlMapping(value = "/api/predict", method = "POST")
    @RestAPI
    public Object predict(String symptomes, String key) {
        if (!ServiceKey.ok(key)) return map("error", "cle invalide");
        List<String> list = normalize(symptomes);
        if (list.isEmpty()) return map("error", "validation", "errors", List.of("Indiquez au moins un symptome."));
        try {
            return predictor.predict(list);
        } catch (Exception e) {
            e.printStackTrace();
            return map("error", "erreur du modele");
        }
    }

    static List<String> normalize(String csv) {
        Set<String> out = new LinkedHashSet<>();
        if (csv != null) {
            for (String s : csv.split("[,;\\n]")) {
                String n = Normalizer.normalize(s.trim().toLowerCase(), Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
                if (!n.isEmpty() && n.length() <= 60 && out.size() < 30) out.add(n);
            }
        }
        return new ArrayList<>(out);
    }

    private static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }
}
