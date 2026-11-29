<%@ include file="/WEB-INF/views/_header.jspf" %>
<%@ page import="java.util.List, mg.medapp.common.Patient" %>
<%
  Patient p = (Patient) request.getAttribute("patient");
  List<String> errors = (List<String>) request.getAttribute("errors");
  List<String> groupes = (List<String>) request.getAttribute("groupes");
  boolean creation = Boolean.TRUE.equals(request.getAttribute("creation"));
%>
<div class="card">
  <h2><%= creation ? "Nouveau patient" : "Modifier le patient #" + p.getId() %></h2>
  <% for (String e : errors) { %><div class="err"><%= Html.esc(e) %></div><% } %>
  <form method="post" enctype="multipart/form-data" action="<%= ctx %><%= creation ? "/patients/creer" : "/patients/modifier" %>">
    <input type="hidden" name="csrf" value="<%= Html.esc(request.getAttribute("csrf")) %>">
    <% if (!creation) { %><input type="hidden" name="patient.id" value="<%= p.getId() %>"><% } %>
    <div class="grid">
      <div><label>Nom *</label><input name="patient.nom" value="<%= Html.esc(p.getNom()) %>" required></div>
      <div><label>Prenom *</label><input name="patient.prenom" value="<%= Html.esc(p.getPrenom()) %>" required></div>
      <div><label>Date de naissance *</label><input type="date" name="patient.dateNaissance" value="<%= Html.esc(p.getDateNaissance()) %>" required></div>
      <div><label>Sexe *</label><select name="patient.sexe">
        <option value="M" <%= "F".equals(p.getSexe()) ? "" : "selected" %>>M</option>
        <option value="F" <%= "F".equals(p.getSexe()) ? "selected" : "" %>>F</option></select></div>
      <div><label>CIN</label><input name="patient.cin" value="<%= Html.esc(p.getCin()) %>"></div>
      <div><label>Telephone</label><input name="patient.telephone" value="<%= Html.esc(p.getTelephone()) %>"></div>
      <div><label>Adresse</label><input name="patient.adresse" value="<%= Html.esc(p.getAdresse()) %>"></div>
      <div><label>Groupe sanguin</label><select name="patient.groupeSanguin">
        <% for (String g : groupes) { %><option value="<%= Html.esc(g) %>" <%= g.equals(p.getGroupeSanguin()) ? "selected" : "" %>><%= g.isEmpty() ? "-" : Html.esc(g) %></option><% } %>
      </select></div>
    </div>
    <label>Allergies (visibles au scan du QR)</label><textarea name="patient.allergies" rows="2"><%= Html.esc(p.getAllergies()) %></textarea>
    <label>Antecedents medicaux (dossier complet uniquement)</label><textarea name="patient.antecedents" rows="4"><%= Html.esc(p.getAntecedents()) %></textarea>
    <% if (creation) { %>
    <h3>Compte patient (optionnel)</h3>
    <div class="grid">
      <div><label>Identifiant de connexion</label><input name="loginCompte" autocomplete="off"></div>
      <div><label>Mot de passe (6 car. min.)</label><input type="password" name="mdpCompte" autocomplete="new-password"></div>
    </div>
    <% } %>
    <p><button class="btn" type="submit">Enregistrer</button>
       <a class="btn sec" href="<%= ctx %>/patients">Annuler</a></p>
  </form>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
