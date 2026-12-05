<% String pageTitle = "Surplus food listing"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<%
  Listing l = (Listing) request.getAttribute("l");
  List<String> errors = (List<String>) request.getAttribute("errors");
  boolean edit = l.id > 0;
  String qty = l.quantity > 0 ? (l.quantity == Math.rint(l.quantity) ? String.valueOf((long) l.quantity) : String.valueOf(l.quantity)) : "";
%>
<div class="card narrow">
  <h1 style="font-size:2rem"><%= edit ? "Edit listing" : "List surplus food" %></h1>
  <p class="muted small">Be accurate with the "best before" time. NGOs will only see this listing until then.</p>
  <% if (errors != null && !errors.isEmpty()) { %><div class="errors"><b>Please fix the following:</b><ul><% for (String e : errors) { %><li><%= h(e) %></li><% } %></ul></div><% } %>
  <form method="post" action="<%= ctx %>/donor/<%= edit ? "edit" : "new" %>"><%= csrf(session) %>
    <% if (edit) { %><input type="hidden" name="id" value="<%= l.id %>"><% } %>
    <label for="foodName">Food name &amp; description</label>
    <input id="foodName" name="foodName" required maxlength="120" placeholder="e.g. Veg Pulao and Dal" value="<%= h(l.foodName) %>">
    <div class="row">
      <div><label for="foodType">Food type</label>
        <select id="foodType" name="foodType"><option<%= sel("Veg", l.foodType) %>>Veg</option><option<%= sel("Non-Veg", l.foodType) %>>Non-Veg</option></select></div>
      <div><label for="quantity">Quantity</label><input id="quantity" name="quantity" type="number" step="0.5" min="0.5" required value="<%= qty %>"></div>
      <div><label for="unit">Unit</label>
        <select id="unit" name="unit"><option<%= sel("servings", l.unit) %>>servings</option><option<%= sel("kg", l.unit) %>>kg</option></select></div>
    </div>
    <div class="row">
      <div><label for="preparedAt">Prepared at</label><input id="preparedAt" name="preparedAt" type="datetime-local" required value="<%= Web.input(l.preparedAt) %>"></div>
      <div><label for="expiryTime">Best before (expiry)</label><input id="expiryTime" name="expiryTime" type="datetime-local" required min="<%= Web.nowInput() %>" value="<%= Web.input(l.expiryTime) %>"></div>
    </div>
    <label for="pickupAddress">Pickup address</label>
    <input id="pickupAddress" name="pickupAddress" required maxlength="255" value="<%= h(l.pickupAddress) %>">
    <div class="row">
      <div><label for="city">City</label><input id="city" name="city" required maxlength="60" value="<%= h(l.city) %>"></div>
      <div><label for="area">Area</label><input id="area" name="area" required maxlength="60" value="<%= h(l.area) %>"></div>
      <div><label for="pincode">Pin code</label><input id="pincode" name="pincode" required pattern="[1-9][0-9]{5}" maxlength="6" value="<%= h(l.pincode) %>"></div>
    </div>
    <label for="remarks">Remarks (optional)</label>
    <textarea id="remarks" name="remarks" rows="2" maxlength="255" placeholder="Packed in steel containers, gate no. 2 …"><%= h(l.remarks) %></textarea>
    <p><button class="btn" type="submit"><%= edit ? "Save changes" : "Publish listing" %></button>
       <a class="btn ghost" href="<%= ctx %>/donor">Cancel</a></p>
  </form>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
