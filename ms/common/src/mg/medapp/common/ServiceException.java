package mg.medapp.common;

import java.util.ArrayList;
import java.util.List;

/** Erreur d'un appel inter-services. unavailable=true : service injoignable / reponse illisible (pas une erreur metier). */
public class ServiceException extends Exception {
    private final boolean unavailable;
    private final List<String> errors;

    public ServiceException(String message, boolean unavailable) { this(message, unavailable, new ArrayList<>()); }

    public ServiceException(String message, boolean unavailable, List<String> errors) {
        super(message);
        this.unavailable = unavailable;
        this.errors = errors;
    }

    public boolean isUnavailable() { return unavailable; }

    /** Messages de validation (formulaire), peut etre vide. */
    public List<String> getErrors() { return errors; }
}
