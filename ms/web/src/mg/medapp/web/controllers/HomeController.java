package mg.medapp.web.controllers;

import mg.framework.ModelAndView;
import mg.framework.MySession;
import mg.framework.annotation.Controller;
import mg.framework.annotation.UrlMapping;
import mg.medapp.common.Web;

/** Pages publiques (aucun login requis). */
@Controller
public class HomeController {

    @UrlMapping(value = "/")
    public ModelAndView root() { return Web.redirect("/home"); }

    @UrlMapping(value = "/home")
    public ModelAndView home(MySession session) {
        ModelAndView mv = Web.view("home");
        mv.setAttribute("user", session.get("user"));
        mv.setAttribute("role", session.get("role"));
        return mv;
    }
}
