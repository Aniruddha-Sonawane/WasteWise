package com.wastewise.web;

import com.wastewise.dao.ListingDAO;
import com.wastewise.dao.StatsDAO;
import com.wastewise.dao.UserDAO;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

@WebServlet("/admin/*")
public class AdminServlet extends BaseServlet {
    private final UserDAO users = new UserDAO();
    private final ListingDAO listings = new ListingDAO();

    @Override protected void get(HttpServletRequest q, HttpServletResponse r) throws Exception {
        switch (path(q)) {
            case "/" -> {
                q.setAttribute("stats", new StatsDAO().global());
                q.setAttribute("pending", users.pendingNgos());
                view(q, r, "admin/dashboard");
            }
            case "/users" -> { q.setAttribute("users", users.findAll()); view(q, r, "admin/users"); }
            case "/listings" -> { q.setAttribute("listings", listings.findAll()); view(q, r, "admin/listings"); }
            default -> r.sendError(404);
        }
    }

    @Override protected void post(HttpServletRequest q, HttpServletResponse r) throws Exception {
        int id = id(q, "id");
        String back = "users".equals(p(q, "back")) ? "/admin/users" : "/admin";
        switch (path(q)) {
            case "/ngo-verify" -> {
                boolean approve = "approve".equals(p(q, "decision"));
                users.verifyNgo(id, approve);
                ok(q, approve ? "NGO verified. It can now log in and accept donations." : "NGO registration rejected.");
            }
            case "/block" -> { users.block(id); ok(q, "User blocked."); }
            case "/unblock" -> { users.unblock(id); ok(q, "User unblocked."); }
            case "/delete" -> {
                if (users.remove(id)) ok(q, "User removed.");
                else err(q, "This user has donation history and cannot be removed. Block the account instead.");
            }
            default -> { r.sendError(404); return; }
        }
        go(q, r, back);
    }
}
