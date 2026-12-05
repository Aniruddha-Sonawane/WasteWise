<% String pageTitle = "Log in"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<div class="card narrow" style="max-width:460px">
  <h1 style="font-size:2rem">Welcome back</h1>
  <% String error = (String) request.getAttribute("error"); if (error != null) { %><div class="errors"><%= h(error) %></div><% } %>
  <form method="post" action="<%= ctx %>/login"><%= csrf(session) %>
    <label for="email">E-mail</label>
    <input id="email" name="email" type="email" required autofocus autocomplete="username" value="<%= h(request.getParameter("email")) %>">
    <label for="password">Password</label>
    <input id="password" name="password" type="password" required autocomplete="current-password">
    <p><button class="btn" type="submit">Log in</button></p>
  </form>
  <p class="muted small">New here? <a href="<%= ctx %>/register?type=donor">Register as a donor</a> or <a href="<%= ctx %>/register?type=ngo">register an NGO</a>.</p>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
