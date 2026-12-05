<% String pageTitle = "My donations"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% List<Listing> items = (List<Listing>) request.getAttribute("listings"); %>
<div class="page">
  <div class="page-head"><h1>Hello, <%= h(me.displayName()) %></h1><span class="spacer"></span>
    <a class="btn alt" href="<%= ctx %>/donor/new">+ List surplus food</a></div>
  <%@ include file="/WEB-INF/views/_stats.jspf" %>
  <h2>My listings &amp; donation history</h2>
  <% if (items.isEmpty()) { %>
    <div class="empty">Nothing listed yet. When you have surplus food, list it here and nearby NGOs will see it instantly.</div>
  <% } else { %>
  <div class="tablewrap"><table>
    <thead><tr><th>Food</th><th>Quantity</th><th>Best before</th><th>Status</th><th>NGO &amp; pickup</th><th>Actions</th></tr></thead>
    <tbody>
    <% for (Listing l : items) { %>
      <tr>
        <td><%= dot(l.foodType) %><b><%= h(l.foodName) %></b><div class="muted small"><%= h(l.area) %>, <%= h(l.city) %></div></td>
        <td><%= h(l.qtyFmt()) %></td>
        <td><%= h(l.expiryFmt()) %><% if ("Available".equals(l.status)) { %><div class="small <%= l.urgent() ? "" : "muted" %>"><%= h(l.remaining()) %></div><% } %></td>
        <td><%= badge(l.status) %></td>
        <td>
          <% if (l.donationId != null && !"Cancelled".equals(l.status)) { %>
            <b><%= h(l.ngoName) %></b><br><span class="small">Pickup: <%= h(l.pickupFmt()) %></span>
            <% if (l.accepted()) { %><br><span class="small muted">📞 <%= h(l.ngoPhone) %></span><% } %>
          <% } else { %><span class="muted">–</span><% } %>
        </td>
        <td><div class="actions">
          <% if ("Available".equals(l.status)) { %>
            <a class="btn ghost sm" href="<%= ctx %>/donor/edit?id=<%= l.id %>">Edit</a>
          <% } %>
          <% if ("Accepted".equals(l.status)) { %>
            <form class="inline" method="post" action="<%= ctx %>/donor/confirm"><%= csrf(session) %><input type="hidden" name="id" value="<%= l.id %>"><button class="btn sm" type="submit">Confirm pickup</button></form>
          <% } %>
          <% if ("Accepted".equals(l.status) || "Confirmed".equals(l.status)) { %>
            <a class="btn <%= l.donorChecklistDone() ? "ghost" : "alt" %> sm" href="<%= ctx %>/donor/checklist?id=<%= l.id %>"><%= l.donorChecklistDone() ? "Checklist ✓" : "Safety checklist" %></a>
          <% } %>
          <% if ("Available".equals(l.status) || "Accepted".equals(l.status) || "Confirmed".equals(l.status)) { %>
            <form class="inline" method="post" action="<%= ctx %>/donor/cancel" onsubmit="return confirm('Cancel this listing?')"><%= csrf(session) %><input type="hidden" name="id" value="<%= l.id %>"><button class="btn ghost sm" type="submit">Cancel</button></form>
          <% } %>
        </div></td>
      </tr>
    <% } %>
    </tbody></table></div>
  <% } %>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
