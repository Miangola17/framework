<%@ include file="/WEB-INF/views/_header.jspf" %>
<%@ page import="java.util.List, java.util.Map, com.google.gson.JsonObject" %>
<%
  JsonObject r = (JsonObject) request.getAttribute("resultat");
  List<String> errors = (List<String>) request.getAttribute("errors");
  List<String> connus = (List<String>) request.getAttribute("connus");
%>
<div class="card">
  <h2>Aide a la classification des symptomes</h2>
  <p class="mut">Aide a la decision uniquement : ce n'est pas un diagnostic.</p>
  <% for (String e : errors) { %><div class="err"><%= Html.esc(e) %></div><% } %>
  <form method="post" action="<%= ctx %>/prediction/analyser">
    <input type="hidden" name="csrf" value="<%= Html.esc(request.getAttribute("csrf")) %>">
    <label for="symptomes">Symptomes (separes par des virgules)</label>
    <input id="symptomes" name="symptomes" value="<%= Html.esc(request.getAttribute("saisie")) %>" placeholder="fievre, toux, maux de tete" required>
    <% if (!connus.isEmpty()) { %>
    <p class="mut">Symptomes connus (cliquer pour ajouter) :
      <% for (String s : connus) { %><a href="#" class="chip" data-s="<%= Html.esc(s) %>"><%= Html.esc(s.replace('_', ' ')) %></a> <% } %></p>
    <% } %>
    <p><button class="btn" type="submit">Analyser</button></p>
  </form>
</div>
<% if (r != null) { %>
<div class="card">
  <h3>Resultat : <%= Html.esc(r.get("classe").getAsString()) %> <span class="mut">(score <%= Html.esc(r.get("score").getAsString()) %>)</span></h3>
  <table>
    <tr><th>Classe</th><th>Score</th></tr>
    <% for (Map.Entry<String, com.google.gson.JsonElement> e : r.getAsJsonObject("scores").entrySet()) { %>
    <tr><td><%= Html.esc(e.getKey()) %></td><td><%= Html.esc(e.getValue().getAsString()) %></td></tr>
    <% } %>
  </table>
  <p class="mut">Modele : <%= Html.esc(r.get("modele").getAsString()) %></p>
  <p class="mut"><%= Html.esc(r.get("avertissement").getAsString()) %></p>
</div>
<% } %>
<script>
document.querySelectorAll('.chip').forEach(function (a) {
  a.addEventListener('click', function (ev) {
    ev.preventDefault();
    var i = document.getElementById('symptomes');
    i.value = i.value.trim() ? i.value.trim().replace(/,$/, '') + ', ' + a.dataset.s : a.dataset.s;
  });
});
</script>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
