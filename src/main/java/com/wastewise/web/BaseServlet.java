package com.wastewise.web;

import com.wastewise.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;

/** Common helpers. Subclasses implement get()/post(); any exception is logged and shown on the error page. */
public abstract class BaseServlet extends HttpServlet {
    protected void get(HttpServletRequest q, HttpServletResponse r) throws Exception { r.sendError(404); }
    protected void post(HttpServletRequest q, HttpServletResponse r) throws Exception { r.sendError(404); }

    @Override protected final void doGet(HttpServletRequest q, HttpServletResponse r) throws ServletException, IOException {
        try { get(q, r); } catch (ServletException | IOException e) { throw e; }
        catch (Exception e) { log("Error handling GET " + q.getRequestURI(), e); throw new ServletException(e); }
    }
    @Override protected final void doPost(HttpServletRequest q, HttpServletResponse r) throws ServletException, IOException {
        try { post(q, r); } catch (ServletException | IOException e) { throw e; }
        catch (Exception e) { log("Error handling POST " + q.getRequestURI(), e); throw new ServletException(e); }
    }

    protected User me(HttpServletRequest q) {
        HttpSession s = q.getSession(false);
        return s == null ? null : (User) s.getAttribute("user");
    }
    protected void view(HttpServletRequest q, HttpServletResponse r, String name) throws ServletException, IOException {
        q.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(q, r);
    }
    protected void go(HttpServletRequest q, HttpServletResponse r, String path) throws IOException {
        r.sendRedirect(q.getContextPath() + path);
    }
    protected void ok(HttpServletRequest q, String msg) { q.getSession().setAttribute("flash", "ok|" + msg); }
    protected void err(HttpServletRequest q, String msg) { q.getSession().setAttribute("flash", "err|" + msg); }
    protected String p(HttpServletRequest q, String name) {
        String v = q.getParameter(name);
        return v == null ? "" : v.trim();
    }
    protected int id(HttpServletRequest q, String name) {
        try { return Integer.parseInt(p(q, name)); } catch (NumberFormatException e) { return -1; }
    }
    protected String path(HttpServletRequest q) {
        String s = q.getPathInfo();
        return (s == null || s.isEmpty()) ? "/" : s;
    }
    protected static String home(User u) {
        return switch (u.role) { case "Donor" -> "/donor"; case "NGO" -> "/ngo"; default -> "/admin"; };
    }
}
