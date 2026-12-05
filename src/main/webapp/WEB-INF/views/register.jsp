<% String pageTitle = "Register"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<%
  boolean ngo = "ngo".equals(request.getAttribute("type"));
  List<String> errors = (List<String>) request.getAttribute("errors");
  String selType = request.getParameter("businessType");
%>
<div class="card narrow">
  <h1 style="font-size:2rem"><%= ngo ? "Register your NGO" : "Register as a food donor" %></h1>
  <p class="muted small"><%= ngo ? "Your registration will be checked by the administrator before you can accept donations." : "Restaurants, hostels, canteens, caterers and marriage halls can list surplus food straight away." %>
     &nbsp;<a href="<%= ctx %>/register?type=<%= ngo ? "donor" : "ngo" %>"><%= ngo ? "I'm a food donor instead" : "I'm an NGO instead" %></a></p>
  <% if (errors != null && !errors.isEmpty()) { %><div class="errors"><b>Please fix the following:</b><ul><% for (String e : errors) { %><li><%= h(e) %></li><% } %></ul></div><% } %>
  <form method="post" action="<%= ctx %>/register"><%= csrf(session) %>
    <input type="hidden" name="type" value="<%= ngo ? "ngo" : "donor" %>">
    <label for="orgName"><%= ngo ? "Organisation name" : "Business name" %></label>
    <input id="orgName" name="orgName" required maxlength="120" value="<%= h(request.getParameter("orgName")) %>">
    <% if (ngo) { %>
      <div class="row">
        <div><label for="regNo">Registration number</label><input id="regNo" name="regNo" required maxlength="40" value="<%= h(request.getParameter("regNo")) %>"></div>
        <div><label for="peopleServed">People served (approx.)</label><input id="peopleServed" name="peopleServed" type="number" min="0" required value="<%= h(request.getParameter("peopleServed")) %>"></div>
      </div>
    <% } else { %>
      <label for="businessType">Business type</label>
      <select id="businessType" name="businessType" required>
        <option value="">Select…</option>
        <% for (String t : com.wastewise.web.RegisterServlet.TYPES) { %><option<%= sel(t, selType) %>><%= h(t) %></option><% } %>
      </select>
    <% } %>
    <div class="row">
      <div><label for="name">Contact person</label><input id="name" name="name" required maxlength="100" value="<%= h(request.getParameter("name")) %>"></div>
      <div><label for="phone">Mobile number</label><input id="phone" name="phone" inputmode="tel" required placeholder="9876543210" value="<%= h(request.getParameter("phone")) %>"></div>
    </div>
    <label for="email">E-mail</label>
    <input id="email" name="email" type="email" required maxlength="120" autocomplete="username" value="<%= h(request.getParameter("email")) %>">
    <label for="address">Address</label>
    <input id="address" name="address" required maxlength="255" value="<%= h(request.getParameter("address")) %>">
    <div class="row">
      <div><label for="city">City</label><input id="city" name="city" required maxlength="60" value="<%= h(request.getParameter("city")) %>"></div>
      <div><label for="area">Area / locality</label><input id="area" name="area" required maxlength="60" value="<%= h(request.getParameter("area")) %>"></div>
      <div><label for="pincode">Pin code</label><input id="pincode" name="pincode" required pattern="[1-9][0-9]{5}" maxlength="6" inputmode="numeric" value="<%= h(request.getParameter("pincode")) %>"></div>
    </div>
    <div class="row">
      <div><label for="password">Password</label><input id="password" name="password" type="password" required minlength="8" autocomplete="new-password"></div>
      <div><label for="confirm">Confirm password</label><input id="confirm" name="confirm" type="password" required minlength="8" autocomplete="new-password"></div>
    </div>
    <p class="muted small">At least 8 characters, with letters and digits.</p>
    <p><button class="btn" type="submit">Create account</button></p>
  </form>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
