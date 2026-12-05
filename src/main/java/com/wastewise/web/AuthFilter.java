package com.wastewise.web;

import com.wastewise.dao.UserDAO;
import com.wastewise.model.User;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;

/** Security gate: CSRF token on every POST, role-based access to /donor, /ngo, /admin, security headers. */
@WebFilter("/*")
public class AuthFilter implements Filter {
    private static final SecureRandom RNG = new SecureRandom();
    private final UserDAO users = new UserDAO();

    @Override
    public void doFilter(ServletRequest rq, ServletResponse rs, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest q = (HttpServletRequest) rq;
        HttpServletResponse r = (HttpServletResponse) rs;
        String path = q.getRequestURI().substring(q.getContextPath().length());

        r.setHeader("X-Content-Type-Options", "nosniff");
        r.setHeader("X-Frame-Options", "DENY");
        r.setHeader("Referrer-Policy", "same-origin");
        if (path.startsWith("/css/") || path.startsWith("/img/") || path.equals("/healthz")) { chain.doFilter(rq, rs); return; }

        HttpSession s = q.getSession(true);
        if (s.getAttribute("csrf") == null) {
            byte[] b = new byte[24];
            RNG.nextBytes(b);
            s.setAttribute("csrf", Base64.getUrlEncoder().withoutPadding().encodeToString(b));
        }
        if ("POST".equalsIgnoreCase(q.getMethod())) {
            String t = q.getParameter("_csrf");
            if (t == null || !t.equals(s.getAttribute("csrf"))) {
                r.sendError(403, "Invalid or missing security token. Please go back, refresh the page and try again.");
                return;
            }
        }

        String need = path.startsWith("/donor") ? "Donor" : path.startsWith("/ngo") ? "NGO" : path.startsWith("/admin") ? "Admin" : null;
        if (need != null) {
            User u = (User) s.getAttribute("user");
            if (u == null) {
                s.setAttribute("flash", "err|Please log in to continue.");
                r.sendRedirect(q.getContextPath() + "/login");
                return;
            }
            if (!need.equals(u.role)) { r.sendError(403, "You do not have access to this page."); return; }
            try {   // blocked / rejected users lose access immediately
                if (!"Active".equals(users.statusOf(u.id))) {
                    s.invalidate();
                    r.sendRedirect(q.getContextPath() + "/login");
                    return;
                }
            } catch (Exception e) { throw new ServletException(e); }
        }
        chain.doFilter(rq, rs);
    }
}
