<% String pageTitle = "All donations"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% List<Listing> items = (List<Listing>) request.getAttribute("listings"); %>
<div class="page">
  <div class="page-head"><h1>All listings &amp; donations</h1></div>
  <% if (items.isEmpty()) { %><div class="empty">No listings yet.</div><% } else { %>
  <div class="tablewrap"><table>
    <thead><tr><th>#</th><th>Food</th><th>Donor</th><th>Quantity</th><th>Best before</th><th>Status</th><th>NGO</th><th>Pickup</th></tr></thead><tbody>
    <% for (Listing l : items) { %>
      <tr><td><%= l.id %></td><td><%= dot(l.foodType) %><%= h(l.foodName) %><div class="small muted"><%= h(l.area) %>, <%= h(l.city) %></div></td>
        <td><%= h(l.donorName) %></td><td><%= h(l.qtyFmt()) %></td><td><%= h(l.expiryFmt()) %></td><td><%= badge(l.status) %></td>
        <td><%= l.ngoName == null ? "–" : h(l.ngoName) %></td><td><%= l.pickupTime == null ? "–" : h(l.pickupFmt()) %></td></tr>
    <% } %></tbody></table></div>
  <% } %>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
