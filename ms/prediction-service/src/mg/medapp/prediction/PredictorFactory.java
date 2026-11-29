package mg.medapp.prediction;

import mg.medapp.common.AppConfig;

/** Instancie le modele designe par medapp.predictor.class (defaut : StubPredictor). */
public final class PredictorFactory {
    private PredictorFactory() {}

    public static Predictor create() {
        String cls = AppConfig.get("medapp.predictor.class", StubPredictor.class.getName());
        try {
            return (Predictor) Class.forName(cls).getDeclaredConstructor().newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("Modele de prediction introuvable : " + cls, e);
        }
    }
}
