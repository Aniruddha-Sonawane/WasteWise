package com.wastewise.web;

import com.wastewise.dao.ListingDAO;
import com.wastewise.dao.StatsDAO;
import com.wastewise.model.Listing;
import com.wastewise.model.User;
import com.wastewise.util.Web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.time.LocalDateTime;

@WebServlet("/ngo/*")
public class NgoServlet extends BaseServlet {
    private final ListingDAO listings = new ListingDAO();

    @Override protected void get(HttpServletRequest q, HttpServletResponse r) throws Exception {
        User me = me(q);
        switch (path(q)) {
            case "/" -> {
                q.setAttribute("pickups", listings.findForNgo(me.id));
                q.setAttribute("stats", new StatsDAO().forNgo(me.id));
                view(q, r, "ngo/dashboard");
            }
            case "/browse" -> {
                boolean first = q.getParameter("city") == null && q.getParameter("area") == null && q.getParameter("pincode") == null;
                String city = first ? me.city : p(q, "city");
                String area = p(q, "area"), pin = p(q, "pincode");
                q.setAttribute("city", city); q.setAttribute("area", area); q.setAttribute("pin", pin);
                q.setAttribute("results", listings.findAvailable(city, area, pin));
                view(q, r, "ngo/browse");
            }
            default -> r.sendError(404);
        }
    }

    @Override protected void post(HttpServletRequest q, HttpServletResponse r) throws Exception {
        User me = me(q);
        int id = id(q, "id");
        switch (path(q)) {
            case "/accept" -> {
                LocalDateTime pickup = Web.parseDT(p(q, "pickupTime"));
                if (pickup == null) { err(q, "Please choose a pickup date and time."); go(q, r, "/ngo/browse"); return; }
                if (pickup.isBefore(LocalDateTime.now().minusMinutes(1))) { err(q, "The pickup time cannot be in the past."); go(q, r, "/ngo/browse"); return; }
                if (listings.accept(id, me.id, pickup)) {
                    ok(q, "Donation accepted! The donor will confirm the pickup time. Contact details are now visible.");
                    go(q, r, "/ngo");
                } else {
                    err(q, "Could not accept: the food was taken by another NGO, has expired, or your pickup time is not before the expiry time.");
                    go(q, r, "/ngo/browse");
                }
            }
            case "/withdraw" -> {
                if (listings.withdraw(id, me.id)) ok(q, "You withdrew from this donation. It is available to other NGOs again.");
                else err(q, "Could not withdraw from this donation.");
                go(q, r, "/ngo");
            }
            case "/complete" -> {
                if (q.getParameter("noSpoilage") == null || q.getParameter("withinExpiry") == null) {
                    err(q, "Please tick both pickup-time quality checks. If the food is not fine, use 'Reject food'.");
                } else if (listings.complete(id, me.id, p(q, "remarks").isEmpty() ? null : p(q, "remarks"))) {
                    ok(q, "Donation completed. Thank you for fighting food waste!");
                } else {
                    err(q, "Cannot complete: the donor must confirm the pickup and finish the safety checklist, and the food must still be within its expiry time.");
                }
                go(q, r, "/ngo");
            }
            case "/reject" -> {
                String why = p(q, "remarks").isEmpty() ? "Rejected at pickup" : p(q, "remarks");
                if (listings.rejectUnsafe(id, me.id, why.length() > 255 ? why.substring(0, 255) : why)) ok(q, "Food rejected and the donation closed.");
                else err(q, "Could not reject this donation.");
                go(q, r, "/ngo");
            }
            default -> r.sendError(404);
        }
    }
}
