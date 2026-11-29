<%@ include file="/WEB-INF/views/_header.jspf" %>
<%@ page import="mg.medapp.common.Patient" %>
<%
  Patient p = (Patient) request.getAttribute("patient");
  boolean medecin = "medecin".equals(_role);
%>
<%
  String info = (String) request.getAttribute("info");
%>
<% if ("compte_ko".equals(info)) { %><div class="err">Le compte n'a pas pu etre cree (identifiant deja pris ou invalide, mot de passe &lt; 6 car.). Reessayez ci-dessous.</div><% } %>
<% if ("compte_ok".equals(info)) { %><div class="card">Compte patient cree.</div><% } %>
<div class="card">
  <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px">
    <h2><%= Html.esc(p.getNom()) %> <%= Html.esc(p.getPrenom()) %> <span class="mut">#<%= p.getId() %></span></h2>
    <% if (medecin) { %><div>
      <a class="btn sec" href="<%= ctx %>/patients/modifier?id=<%= p.getId() %>">Modifier</a>
      <form class="inline" method="post" action="<%= ctx %>/patients/supprimer" onsubmit="return confirm('Supprimer ce patient ?')">
        <input type="hidden" name="id" value="<%= p.getId() %>"><input type="hidden" name="csrf" value="<%= Html.esc(request.getAttribute("csrf")) %>"><button class="btn dng" type="submit">Supprimer</button></form>
    </div><% } %>
  </div>
  <div class="grid">
    <div>
      <p><b>Naissance :</b> <%= Html.esc(p.getDateNaissance()) %> &nbsp; <b>Sexe :</b> <%= Html.esc(p.getSexe()) %></p>
      <p><b>CIN :</b> <%= Html.esc(p.getCin()) %></p>
      <p><b>Telephone :</b> <%= Html.esc(p.getTelephone()) %></p>
      <p><b>Adresse :</b> <%= Html.esc(p.getAdresse()) %></p>
      <p><b>Groupe sanguin :</b> <%= Html.esc(p.getGroupeSanguin()) %></p>
    </div>
    <div style="text-align:center">
      <img src="<%= Html.esc(request.getAttribute("qrUrl")) %>" alt="QR code" width="180" height="180">
      <p class="mut" style="font-size:.8em;word-break:break-all"><%= Html.esc(request.getAttribute("scanUrl")) %></p>
    </div>
  </div>
  <h3>Allergies</h3><p><%= Html.esc(p.getAllergies()) %></p>
  <h3>Antecedents medicaux</h3><p style="white-space:pre-wrap"><%= Html.esc(p.getAntecedents()) %></p>
</div>
<% if (medecin) { %>
<div class="card">
  <h3>Compte de connexion du patient</h3>
  <p class="mut">Permet au patient de consulter son dossier (lecture seule).</p>
  <form method="post" action="<%= ctx %>/patients/compte">
    <input type="hidden" name="csrf" value="<%= Html.esc(request.getAttribute("csrf")) %>">
    <input type="hidden" name="id" value="<%= p.getId() %>">
    <div class="grid">
      <div><label>Identifiant (3-50 car. : a-z 0-9 . _ -)</label><input name="login" required autocomplete="off"></div>
      <div><label>Mot de passe (6 car. min.)</label><input type="password" name="mdp" required autocomplete="new-password"></div>
    </div>
    <p><button class="btn" type="submit">Creer le compte</button></p>
  </form>
</div>
<% } %>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
