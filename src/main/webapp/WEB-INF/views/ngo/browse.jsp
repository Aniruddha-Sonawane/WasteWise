<% String pageTitle = "Find food nearby"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% List<Listing> results = (List<Listing>) request.getAttribute("results"); %>
<div class="page">
  <div class="page-head"><h1>Food available near you</h1></div>
  <form class="card" method="get" action="<%= ctx %>/ngo/browse">
    <div class="row">
      <div><label for="city">City</label><input id="city" name="city" value="<%= h(request.getAttribute("city")) %>"></div>
      <div><label for="area">Area</label><input id="area" name="area" value="<%= h(request.getAttribute("area")) %>"></div>
      <div><label for="pincode">Pin code</label><input id="pincode" name="pincode" maxlength="6" value="<%= h(request.getAttribute("pin")) %>"></div>
    </div>
    <p style="margin-bottom:0"><button class="btn" type="submit">Search</button> <span class="muted small">Sorted by earliest expiry. Leave a field blank to widen the search.</span></p>
  </form>
  <br>
  <% if (results.isEmpty()) { %>
    <div class="empty">No unexpired donations match your search right now. Try a wider area or check back soon.</div>
  <% } else { %>
  <div class="tickets">
    <% for (Listing l : results) { %>
    <div class="ticket">
      <header><div><h3><%= dot(l.foodType) %><%= h(l.foodName) %></h3><div class="muted small"><%= h(l.donorName) %></div></div>
        <span class="timer <%= l.urgent() ? "urgent" : "" %>"><%= h(l.remaining()) %></span></header>
      <div class="body">
        <div class="qty"><%= h(l.qtyFmt()) %></div>
        <dl class="kv">
          <dt>Location</dt><dd><%= h(l.area) %>, <%= h(l.city) %> – <%= h(l.pincode) %></dd>
          <dt>Prepared</dt><dd><%= h(l.preparedFmt()) %></dd>
          <dt>Best before</dt><dd><b><%= h(l.expiryFmt()) %></b></dd>
          <% if (l.remarks != null) { %><dt>Remarks</dt><dd><%= h(l.remarks) %></dd><% } %>
        </dl>
        <p class="muted small" style="margin:6px 0 0">Exact address and contact details are shared once you accept.</p>
      </div>
      <form class="foot" method="post" action="<%= ctx %>/ngo/accept"><%= csrf(session) %>
        <input type="hidden" name="id" value="<%= l.id %>">
        <label style="margin-top:0" for="pt<%= l.id %>">Your pickup time (before expiry)</label>
        <input id="pt<%= l.id %>" name="pickupTime" type="datetime-local" required min="<%= Web.nowInput() %>" max="<%= Web.input(l.expiryTime.minusMinutes(1)) %>">
        <p style="margin:12px 0 0"><button class="btn alt" type="submit">Accept &amp; schedule pickup</button></p>
      </form>
    </div>
    <% } %>
  </div>
  <% } %>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
