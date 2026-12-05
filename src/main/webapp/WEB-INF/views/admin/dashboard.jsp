<% String pageTitle = "Admin overview"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% List<User> pending = (List<User>) request.getAttribute("pending"); Stats gs = (Stats) request.getAttribute("stats"); %>
<div class="page">
  <div class="page-head"><h1>Administration</h1></div>
  <%@ include file="/WEB-INF/views/_stats.jspf" %>
  <div class="stats">
    <div class="stat"><b><%= gs.activeDonors %></b><span>active donors</span></div>
    <div class="stat"><b><%= gs.activeNgos %></b><span>verified NGOs</span></div>
    <div class="stat"><b><%= gs.openListings %></b><span>open listings</span></div>
    <div class="stat <%= pending.isEmpty() ? "" : "hot" %>"><b><%= pending.size() %></b><span>NGOs awaiting verification</span></div>
  </div>
  <h2>NGO verification queue</h2>
  <% if (pending.isEmpty()) { %><div class="empty">No NGO registrations are waiting.</div><% } else { %>
  <div class="tablewrap"><table>
    <thead><tr><th>Organisation</th><th>Registration no.</th><th>People served</th><th>Contact</th><th>Location</th><th>Decision</th></tr></thead><tbody>
    <% for (User n : pending) { %>
      <tr><td><b><%= h(n.ngoName) %></b></td><td><%= h(n.registrationNo) %></td><td><%= n.peopleServed %></td>
        <td><%= h(n.name) %><br><span class="small muted"><%= h(n.phone) %> · <%= h(n.email) %></span></td>
        <td><%= h(n.area) %>, <%= h(n.city) %> <%= h(n.pincode) %></td>
        <td><div class="actions">
          <form class="inline" method="post" action="<%= ctx %>/admin/ngo-verify"><%= csrf(session) %><input type="hidden" name="id" value="<%= n.id %>"><input type="hidden" name="decision" value="approve"><button class="btn sm" type="submit">Verify</button></form>
          <form class="inline" method="post" action="<%= ctx %>/admin/ngo-verify"><%= csrf(session) %><input type="hidden" name="id" value="<%= n.id %>"><input type="hidden" name="decision" value="reject"><button class="btn danger sm" type="submit">Reject</button></form>
        </div></td></tr>
    <% } %></tbody></table></div>
  <% } %>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
