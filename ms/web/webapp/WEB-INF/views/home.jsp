<%@ include file="/WEB-INF/views/_header.jspf" %>
<div class="card">
  <h1>Dossier medical patient</h1>
  <p>Chaque patient possede un identifiant unique et un QR code. Scanner le QR affiche les informations d'urgence ;
     le dossier complet est reserve aux utilisateurs connectes (medecin ou patient).</p>
  <% if (_user == null) { %><a class="btn" href="<%= ctx %>/login">Se connecter</a><% } %>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
