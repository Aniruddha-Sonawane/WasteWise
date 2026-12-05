package com.wastewise.web;

import com.wastewise.dao.UserDAO;
import com.wastewise.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.util.concurrent.ConcurrentHashMap;

@WebServlet(urlPatterns = {"/login", "/logout"})
public class LoginServlet extends BaseServlet {
    private final UserDAO users = new UserDAO();
    /** Very small brute-force guard: failed attempts per e-mail (cleared on success / after 10 minutes). */
    private final ConcurrentHashMap<String, long[]> fails = new ConcurrentHashMap<>();

    @Override protected void get(HttpServletRequest q, HttpServletResponse r) throws Exception {
        if (q.getRequestURI().endsWith("/logout")) { go(q, r, "/home"); return; }
        User u = me(q);
        if (u != null) { go(q, r, home(u)); return; }
        view(q, r, "login");
    }

    @Override protected void post(HttpServletRequest q, HttpServletResponse r) throws Exception {
        if (q.getRequestURI().endsWith("/logout")) {
            q.getSession().invalidate();
            q.getSession(true).setAttribute("flash", "ok|You have been logged out.");
            go(q, r, "/home");
            return;
        }
        String email = p(q, "email").toLowerCase(), pw = q.getParameter("password");
        long[] f = fails.get(email);
        if (f != null && f[0] >= 5 && System.currentTimeMillis() - f[1] < 600_000) {
            q.setAttribute("error", "Too many failed attempts. Please try again in a few minutes.");
            view(q, r, "login");
            return;
        }
        User u = (pw == null || email.isEmpty()) ? null : users.login(email, pw);
        if (u == null) {
            fails.merge(email, new long[]{1, System.currentTimeMillis()}, (a, b) -> new long[]{a[0] + 1, b[1]});
            q.setAttribute("error", "Incorrect e-mail or password.");
            view(q, r, "login");
            return;
        }
        fails.remove(email);
        String why = switch (u.status) {
            case "Pending" -> "Your NGO account is awaiting verification by the administrator.";
            case "Rejected" -> "Your NGO registration was not approved. Please contact the administrator.";
            case "Blocked" -> "This account has been blocked. Please contact the administrator.";
            default -> null;
        };
        if (why != null) { q.setAttribute("error", why); view(q, r, "login"); return; }
        q.changeSessionId();                       // prevent session fixation
        q.getSession().setAttribute("user", u);
        go(q, r, home(u));
    }
}
