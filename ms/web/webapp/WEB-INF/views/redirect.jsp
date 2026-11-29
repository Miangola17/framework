<%@ page contentType="text/html;charset=UTF-8" %><%
    // Le framework n'a pas de redirect : cette vue le fait (target = chemin SANS contexte, defini par le controleur).
    String t = String.valueOf(request.getAttribute("target"));
    if (!t.startsWith("/")) t = "/home";
    response.sendRedirect(request.getContextPath() + t);
%>
