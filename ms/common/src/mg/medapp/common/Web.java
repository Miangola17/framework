package mg.medapp.common;

import mg.framework.ModelAndView;

/** Raccourcis ModelAndView (le framework n'a pas de redirect natif : on passe par la vue redirect.jsp). */
public final class Web {
    private Web() {}

    public static ModelAndView view(String name) {
        ModelAndView mv = new ModelAndView();
        mv.setUrl(name);
        return mv;
    }

    /** target = chemin SANS le contexte, ex : "/patients". */
    public static ModelAndView redirect(String target) {
        ModelAndView mv = view("redirect");
        mv.setAttribute("target", target);
        return mv;
    }

    public static ModelAndView error(String message) {
        ModelAndView mv = view("erreur");
        mv.setAttribute("message", message);
        return mv;
    }

    public static Long parseId(String s) {
        try { return (s == null || s.isBlank()) ? null : Long.valueOf(s.trim()); }
        catch (NumberFormatException e) { return null; }
    }

    public static boolean blank(String s) { return s == null || s.isBlank(); }

    /** "" -> null (pour les colonnes facultatives). */
    public static String nullIfBlank(String s) { return blank(s) ? null : s.trim(); }
}
