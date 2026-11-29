package mg.medapp.prediction;

import java.util.LinkedHashMap;
import java.util.Map;

/** Resultat d'une classification. Serialise tel quel en JSON. */
public class Prediction {
    public String classe;                 // classe la plus probable, ou "indetermine"
    public double score;                  // 0..1
    public Map<String, Double> scores = new LinkedHashMap<>();   // toutes les classes
    public String modele;                 // nom du modele utilise (ex. "STUB")
    public String avertissement = "Aide a la decision uniquement : ce n'est PAS un diagnostic. Seul un medecin peut conclure.";
}
