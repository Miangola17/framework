<%@ include file="/WEB-INF/views/_header.jspf" %>
<div class="card" style="max-width:420px;margin:auto">
  <h2>Connexion</h2>
  <% if (request.getAttribute("message") != null) { %><div class="err"><%= Html.esc(request.getAttribute("message")) %></div><% } %>
  <form method="post" action="<%= ctx %>/login">
    <input type="hidden" name="csrf" value="<%= Html.esc(request.getAttribute("csrf")) %>">
    <label for="login">Identifiant</label><input id="login" name="login" required autofocus>
    <label for="mdp">Mot de passe</label><input id="mdp" name="mdp" type="password" required>
    <p><button class="btn" type="submit">Entrer</button></p>
  </form>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
