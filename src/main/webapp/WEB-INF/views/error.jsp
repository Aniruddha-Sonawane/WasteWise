<% String pageTitle = "Something went wrong"; %>
<%@ include file="/WEB-INF/views/_head.jspf" %>
<%
  Integer code = (Integer) request.getAttribute("jakarta.servlet.error.status_code");
  String msg = (String) request.getAttribute("jakarta.servlet.error.message");
  Throwable ex = (Throwable) request.getAttribute("jakarta.servlet.error.exception");
  String title = code == null ? "Something went wrong" : code == 404 ? "Page not found" : code == 403 ? "Not allowed" : "Something went wrong";
%>
<div class="card narrow">
  <h1><%= h(title) %></h1>
  <p class="muted"><%= (code != null && code == 403 && msg != null) ? h(msg) : ex != null ? "An unexpected error occurred. Please try again; if it keeps happening, contact the administrator." : "The page you are looking for could not be found." %></p>
  <p><a class="btn" href="<%= ctx %>/home">Back to home</a></p>
</div>
<%@ include file="/WEB-INF/views/_foot.jspf" %>
