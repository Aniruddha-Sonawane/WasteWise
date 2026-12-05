<% String pageTitle = "Food safety checklist"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<% Listing l = (Listing) request.getAttribute("l"); %>
<div class="card narrow">
  <h1 style="font-size:2rem">Food safety checklist</h1>
  <p><%= dot(l.foodType) %><b><%= h(l.foodName) %></b> · <%= h(l.qtyFmt()) %> · picked up by <b><%= h(l.ngoName) %></b> at <%= h(l.pickupFmt()) %></p>
  <p class="muted small">This is a self-declaration. Tick every statement that is true. If any is not true, do not hand the food over; cancel the donation instead.</p>
  <form method="post" action="<%= ctx %>/donor/checklist"><%= csrf(session) %>
    <input type="hidden" name="id" value="<%= l.id %>">
    <label class="check"><input type="checkbox" name="cooked" <%= Boolean.TRUE.equals(l.cooked) ? "checked" : "" %>> Food was cooked or prepared on the same day</label>
    <label class="check"><input type="checkbox" name="stored" <%= Boolean.TRUE.equals(l.stored) ? "checked" : "" %>> Food has been stored at a suitable temperature and covered</label>
    <label class="check"><input type="checkbox" name="clean" <%= Boolean.TRUE.equals(l.clean) ? "checked" : "" %>> Food is packed in clean containers</label>
    <label class="check"><input type="checkbox" name="timeRecorded" <%= Boolean.TRUE.equals(l.timeRecorded) ? "checked" : "" %>> Preparation time (<%= h(l.preparedFmt()) %>) is recorded correctly</label>
    <p><button class="btn" type="submit">Save checklist</button> <a class="btn ghost" href="<%= ctx %>/donor">Back</a></p>
  </form>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
