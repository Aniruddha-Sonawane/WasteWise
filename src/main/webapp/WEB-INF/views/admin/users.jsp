<% String pageTitle = "Users"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% List<User> users = (List<User>) request.getAttribute("users"); %>
<div class="page">
  <div class="page-head"><h1>Users</h1></div>
  <div class="tablewrap"><table>
    <thead><tr><th>Name</th><th>Role</th><th>Contact</th><th>Location</th><th>Status</th><th>Actions</th></tr></thead><tbody>
    <% for (User u : users) { %>
      <tr><td><b><%= h(u.displayName()) %></b><% if ("NGO".equals(u.role)) { %><div class="small muted">Reg. <%= h(u.registrationNo) %></div><% } %></td>
        <td><%= h(u.role) %></td><td><%= h(u.name) %><br><span class="small muted"><%= h(u.phone) %> · <%= h(u.email) %></span></td>
        <td><%= h(u.area) %>, <%= h(u.city) %></td><td><%= badge(u.status) %></td>
        <td><% if (!"Admin".equals(u.role)) { %><div class="actions">
          <% if ("Pending".equals(u.status)) { %>
            <form class="inline" method="post" action="<%= ctx %>/admin/ngo-verify"><%= csrf(session) %><input type="hidden" name="back" value="users"><input type="hidden" name="id" value="<%= u.id %>"><input type="hidden" name="decision" value="approve"><button class="btn sm" type="submit">Verify</button></form>
          <% } %>
          <% if ("Blocked".equals(u.status)) { %>
            <form class="inline" method="post" action="<%= ctx %>/admin/unblock"><%= csrf(session) %><input type="hidden" name="back" value="users"><input type="hidden" name="id" value="<%= u.id %>"><button class="btn ghost sm" type="submit">Unblock</button></form>
          <% } else { %>
            <form class="inline" method="post" action="<%= ctx %>/admin/block"><%= csrf(session) %><input type="hidden" name="back" value="users"><input type="hidden" name="id" value="<%= u.id %>"><button class="btn ghost sm" type="submit">Block</button></form>
          <% } %>
          <form class="inline" method="post" action="<%= ctx %>/admin/delete" onsubmit="return confirm('Remove this user permanently?')"><%= csrf(session) %><input type="hidden" name="back" value="users"><input type="hidden" name="id" value="<%= u.id %>"><button class="btn danger sm" type="submit">Remove</button></form>
        </div><% } else { %><span class="muted small">–</span><% } %></td></tr>
    <% } %></tbody></table></div>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
