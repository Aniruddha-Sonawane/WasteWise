<% String pageTitle = "Surplus food, to the people who need it"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% Stats st = (Stats) request.getAttribute("stats"); %>
<section class="hero">
  <div>
    <div class="eyebrow">Food donors · Verified NGOs · One platform</div>
    <h1>Food left over at 10:30&nbsp;pm can be <em>someone's dinner</em> by 11:15.</h1>
    <p class="lead">Restaurants, hostels and marriage halls list surplus cooked food with its expiry time. Verified NGOs nearby accept it, schedule a pickup, and a safety checklist keeps every handover safe.</p>
    <div class="cta">
      <% if (me == null) { %>
        <a class="btn alt" href="<%= ctx %>/register?type=donor">I have surplus food</a>
        <a class="btn" href="<%= ctx %>/register?type=ngo">I represent an NGO</a>
      <% } else { %>
        <a class="btn" href="<%= ctx %>/<%= "Donor".equals(me.role) ? "donor" : "NGO".equals(me.role) ? "ngo" : "admin" %>">Go to my dashboard</a>
      <% } %>
    </div>
  </div>
  <div class="ticket demo" aria-hidden="true">
    <header><div><h3><span class="veg"></span>Veg Pulao &amp; Dal</h3><div class="muted small">Royal Lawns Marriage Hall · Pune</div></div><span class="timer urgent">2h 59m left</span></header>
    <div class="body"><div class="qty">80 servings</div>
      <dl class="kv"><dt>Best before</dt><dd>01:30 AM</dd><dt>Status</dt><dd><span class="badge b-available">Available</span></dd></dl></div>
    <div class="foot small"><b>Pickup 11:15 PM</b> · accepted by a verified NGO</div>
  </div>
</section>

<h2>How it works</h2>
<div class="timeline">
  <div class="step"><h3>List</h3><p class="muted small">The donor lists food, quantity and a "best before" time.</p></div>
  <div class="step"><h3>Match</h3><p class="muted small">Verified NGOs in the area see only unexpired food. The first to accept gets it.</p></div>
  <div class="step"><h3>Check</h3><p class="muted small">Donor and NGO both complete the food safety checklist.</p></div>
  <div class="step"><h3>Save</h3><p class="muted small">The impact dashboard records meals served and food saved.</p></div>
</div>
<div class="band"><div class="wrap">
  <div class="stats">
    <div class="stat"><b><%= st.mealsFmt() %></b><span>approx. meals served</span></div>
    <div class="stat"><b><%= st.donations %></b><span>donations completed</span></div>
    <div class="stat"><b><%= st.activeDonors %></b><span>active donors</span></div>
    <div class="stat"><b><%= st.activeNgos %></b><span>verified NGOs</span></div>
    <div class="stat"><b><%= st.openListings %></b><span>donations open now</span></div>
  </div>
</div></div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
