<%@ include file="/WEB-INF/views/_header.jspf" %>
<div class="card"><h2>Erreur</h2><p><%= Html.esc(request.getAttribute("message")) %></p>
<a class="btn sec" href="<%= ctx %>/home">Retour</a></div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
