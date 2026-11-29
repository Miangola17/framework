<%@ include file="/WEB-INF/views/_header.jspf" %>
<%@ page import="java.util.List, mg.medapp.common.Patient" %>
<% List<Patient> patients = (List<Patient>) request.getAttribute("patients"); %>
<div class="card">
  <div style="display:flex;justify-content:space-between;align-items:center">
    <h2>Patients (<%= patients.size() %>)</h2>
    <a class="btn" href="<%= ctx %>/patients/nouveau">+ Nouveau patient</a>
  </div>
  <% if (patients.isEmpty()) { %><p class="mut">Aucun patient.</p><% } else { %>
  <div style="overflow-x:auto"><table>
    <tr><th>ID</th><th>Nom</th><th>Prenom</th><th>Naissance</th><th>Groupe</th><th></th></tr>
    <% for (Patient p : patients) { %>
    <tr>
      <td><%= p.getId() %></td><td><%= Html.esc(p.getNom()) %></td><td><%= Html.esc(p.getPrenom()) %></td>
      <td><%= Html.esc(p.getDateNaissance()) %></td><td><%= Html.esc(p.getGroupeSanguin()) %></td>
      <td><a href="<%= ctx %>/patients/fiche?id=<%= p.getId() %>">Fiche</a> ·
          <a href="<%= ctx %>/patients/modifier?id=<%= p.getId() %>">Modifier</a></td>
    </tr>
    <% } %>
  </table></div><% } %>
</div>
<%@ include file="/WEB-INF/views/_footer.jspf" %>
