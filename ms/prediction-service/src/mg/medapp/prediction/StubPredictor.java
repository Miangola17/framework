package mg.medapp.prediction;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * *** STUB *** : bouchon a base de regles simples, SANS valeur medicale. Il sert uniquement a valider la chaine
 * web -> prediction-service en attendant le vrai modele. Score = part des symptomes de la maladie presents.
 */
public class StubPredictor implements Predictor {
    private static final Map<String, List<String>> RULES = new LinkedHashMap<>();

    static {
        RULES.put("grippe", Arrays.asList("fievre", "toux", "courbatures", "fatigue", "maux_de_tete"));
        RULES.put("paludisme", Arrays.asList("fievre", "frissons", "sueurs", "maux_de_tete", "nausees"));
        RULES.put("gastro-enterite", Arrays.asList("diarrhee", "vomissements", "douleurs_abdominales", "fievre", "nausees"));
        RULES.put("allergie", Arrays.asList("eruption", "demangeaisons", "eternuements", "yeux_rouges"));
    }

    @Override
    public Prediction predict(List<String> symptomes) {
        Set<String> given = new LinkedHashSet<>(symptomes);
        Prediction p = new Prediction();
        p.modele = "STUB (regles de demonstration, pas un vrai modele)";
        String best = "indetermine";
        double bestScore = 0;
        for (Map.Entry<String, List<String>> e : RULES.entrySet()) {
            long hit = e.getValue().stream().filter(given::contains).count();
            double score = Math.round(100.0 * hit / e.getValue().size()) / 100.0;
            p.scores.put(e.getKey(), score);
            if (score > bestScore) { bestScore = score; best = e.getKey(); }
        }
        p.classe = best;
        p.score = bestScore;
        return p;
    }

    @Override
    public List<String> knownSymptoms() {
        Set<String> all = new LinkedHashSet<>();
        RULES.values().forEach(all::addAll);
        return new ArrayList<>(all);
    }
}
