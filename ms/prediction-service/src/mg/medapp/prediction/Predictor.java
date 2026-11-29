package mg.medapp.prediction;

import java.util.List;

/**
 * Contrat du modele de prediction/classification.
 * POUR BRANCHER LE VRAI MODELE : ecrire UNE classe qui implemente cette interface (constructeur sans argument),
 * puis mettre son nom complet dans medapp.predictor.class (prediction.properties). Rien d'autre a changer.
 */
public interface Predictor {
    /** @param symptomes symptomes normalises (minuscules, sans accents, mots separes par _) */
    Prediction predict(List<String> symptomes) throws Exception;

    /** Symptomes que le modele comprend (proposes dans l'interface web). */
    List<String> knownSymptoms();
}
