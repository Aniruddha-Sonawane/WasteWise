package com.wastewise.web;

import com.wastewise.dao.StatsDAO;
import com.wastewise.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

@WebServlet(urlPatterns = {"/home", "/healthz"})
public class HomeServlet extends BaseServlet {
    @Override protected void get(HttpServletRequest q, HttpServletResponse r) throws Exception {
        if (q.getRequestURI().endsWith("/healthz")) {
            new StatsDAO().global();          // proves DB connectivity
            r.setContentType("text/plain");
            r.getWriter().print("ok");
            return;
        }
        q.setAttribute("stats", new StatsDAO().global());
        view(q, r, "home");
    }
}
