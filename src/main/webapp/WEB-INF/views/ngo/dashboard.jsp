<% String pageTitle = "My pickups"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% List<Listing> items = (List<Listing>) request.getAttribute("pickups"); %>
<div class="page">
  <div class="page-head"><h1>Hello, <%= h(me.displayName()) %></h1><span class="spacer"></span>
    <a class="btn alt" href="<%= ctx %>/ngo/browse">Find food nearby</a></div>
  <%@ include file="/WEB-INF/views/_stats.jspf" %>
  <h2>My pickups &amp; history</h2>
  <% if (items.isEmpty()) { %>
    <div class="empty">You haven't accepted any donation yet. <a href="<%= ctx %>/ngo/browse">See what's available near you.</a></div>
  <% } else { %>
  <div class="tickets">
  <% for (Listing l : items) { %>
    <div class="ticket">
      <header><div><h3><%= dot(l.foodType) %><%= h(l.foodName) %></h3><div class="muted small">from <%= h(l.donorName) %></div></div><%= badge(l.status) %></header>
      <div class="body">
        <div class="qty"><%= h(l.qtyFmt()) %></div>
        <dl class="kv">
          <dt>Pickup time</dt><dd><b><%= h(l.pickupFmt()) %></b></dd>
          <dt>Best before</dt><dd><%= h(l.expiryFmt()) %></dd>
          <% if (!"Cancelled".equals(l.status)) { %>
          <dt>Address</dt><dd><%= h(l.pickupAddress) %>, <%= h(l.area) %>, <%= h(l.city) %> <%= h(l.pincode) %></dd>
          <dt>Donor phone</dt><dd><%= h(l.donorPhone) %></dd>
          <% } %>
          <dt>Donor checklist</dt><dd><%= l.donorChecklistDone() ? "✓ completed" : "⏳ waiting for donor" %></dd>
          <% if ("Accepted".equals(l.status)) { %><dt>Donor</dt><dd>Waiting to confirm the pickup time</dd><% } %>
        </dl>
      </div>
      <% if ("Accepted".equals(l.status) || "Confirmed".equals(l.status)) { %>
      <div class="foot">
        <% if ("Confirmed".equals(l.status) && l.donorChecklistDone()) { %>
        <form method="post" action="<%= ctx %>/ngo/complete"><%= csrf(session) %><input type="hidden" name="id" value="<%= l.id %>">
          <b class="small">Quality check at pickup</b>
          <label class="check"><input type="checkbox" name="noSpoilage"> No unusual smell, colour or spoilage</label>
          <label class="check"><input type="checkbox" name="withinExpiry"> Food is within its expiry time</label>
          <input name="remarks" maxlength="200" placeholder="Remarks (optional)">
          <div class="actions" style="margin-top:12px">
            <button class="btn sm" type="submit">Mark completed</button>
            <button class="btn danger sm" type="submit" formaction="<%= ctx %>/ngo/reject" onclick="return confirm('Reject this food as unsafe? This closes the donation.')">Reject food</button>
          </div>
        </form>
        <% } else { %>
          <p class="small muted" style="margin-top:0">You can complete this pickup once the donor has confirmed and finished the safety checklist.</p>
        <% } %>
        <form method="post" action="<%= ctx %>/ngo/withdraw" onsubmit="return confirm('Withdraw? The food becomes available to other NGOs.')" style="margin-top:8px"><%= csrf(session) %><input type="hidden" name="id" value="<%= l.id %>"><button class="btn ghost sm" type="submit">Can't make it – withdraw</button></form>
      </div>
      <% } %>
    </div>
  <% } %>
  </div>
  <% } %>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
