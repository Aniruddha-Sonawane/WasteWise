package com.wastewise.web;

import com.wastewise.dao.ListingDAO;
import com.wastewise.dao.StatsDAO;
import com.wastewise.model.Listing;
import com.wastewise.model.User;
import com.wastewise.util.Web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.time.LocalDateTime;
import java.util.*;

@WebServlet("/donor/*")
public class DonorServlet extends BaseServlet {
    private final ListingDAO listings = new ListingDAO();

    @Override protected void get(HttpServletRequest q, HttpServletResponse r) throws Exception {
        User me = me(q);
        switch (path(q)) {
            case "/" -> {
                q.setAttribute("listings", listings.findForDonor(me.id));
                q.setAttribute("stats", new StatsDAO().forDonor(me.id));
                view(q, r, "donor/dashboard");
            }
            case "/new" -> {
                Listing l = new Listing();
                l.pickupAddress = me.address; l.city = me.city; l.area = me.area; l.pincode = me.pincode;
                l.foodType = "Veg"; l.unit = "servings";
                q.setAttribute("l", l);
                view(q, r, "donor/listing-form");
            }
            case "/edit" -> {
                Listing l = owned(q, me);
                if (l == null || !"Available".equals(l.status)) { err(q, "Only listings that are still Available can be edited."); go(q, r, "/donor"); return; }
                q.setAttribute("l", l);
                view(q, r, "donor/listing-form");
            }
            case "/checklist" -> {
                Listing l = owned(q, me);
                if (l == null || l.donationId == null || !("Accepted".equals(l.status) || "Confirmed".equals(l.status))) {
                    err(q, "The checklist is available once an NGO has accepted your listing."); go(q, r, "/donor"); return;
                }
                q.setAttribute("l", l);
                view(q, r, "donor/checklist");
            }
            default -> r.sendError(404);
        }
    }

    @Override protected void post(HttpServletRequest q, HttpServletResponse r) throws Exception {
        User me = me(q);
        switch (path(q)) {
            case "/new", "/edit" -> save(q, r, me, path(q).equals("/edit"));
            case "/cancel" -> {
                if (listings.cancel(id(q, "id"), me.id)) ok(q, "Listing cancelled."); else err(q, "This listing can no longer be cancelled.");
                go(q, r, "/donor");
            }
            case "/confirm" -> {
                if (listings.confirm(id(q, "id"), me.id)) ok(q, "Pickup confirmed. Please complete the food safety checklist before handover.");
                else err(q, "Nothing to confirm for this listing.");
                go(q, r, "/donor");
            }
            case "/checklist" -> {
                int id = id(q, "id");
                boolean a = q.getParameter("cooked") != null, b = q.getParameter("stored") != null,
                        c = q.getParameter("clean") != null, d = q.getParameter("timeRecorded") != null;
                if (!(a && b && c && d)) {
                    err(q, "All four items must be ticked. If any of them is not true, please cancel this donation instead.");
                    go(q, r, "/donor/checklist?id=" + id);
                    return;
                }
                if (listings.saveDonorChecklist(id, me.id, a, b, c, d)) ok(q, "Food safety checklist saved. The NGO can now complete the pickup.");
                else err(q, "Could not save the checklist for this listing.");
                go(q, r, "/donor");
            }
            default -> r.sendError(404);
        }
    }

    private Listing owned(HttpServletRequest q, User me) throws Exception {
        Listing l = listings.find(id(q, "id"));
        return (l != null && l.donorId == me.id) ? l : null;
    }

    private void save(HttpServletRequest q, HttpServletResponse r, User me, boolean edit) throws Exception {
        Listing l = new Listing();
        l.id = id(q, "id");
        l.donorId = me.id;
        l.foodName = p(q, "foodName");
        l.foodType = p(q, "foodType");
        l.unit = p(q, "unit");
        l.pickupAddress = p(q, "pickupAddress");
        l.city = p(q, "city"); l.area = p(q, "area"); l.pincode = p(q, "pincode");
        l.remarks = p(q, "remarks").isEmpty() ? null : p(q, "remarks");
        l.preparedAt = Web.parseDT(p(q, "preparedAt"));
        l.expiryTime = Web.parseDT(p(q, "expiryTime"));
        try { l.quantity = Double.parseDouble(p(q, "quantity")); } catch (NumberFormatException e) { l.quantity = -1; }

        List<String> e = new ArrayList<>();
        if (!Web.len(l.foodName, 2, 120)) e.add("Enter the food name / description (2-120 characters).");
        if (!List.of("Veg", "Non-Veg").contains(l.foodType)) e.add("Select the food type.");
        if (!List.of("servings", "kg").contains(l.unit)) e.add("Select the unit.");
        if (!(l.quantity > 0 && l.quantity <= 100000)) e.add("Quantity must be greater than 0.");
        if (l.preparedAt == null) e.add("Enter the preparation time.");
        if (l.expiryTime == null) e.add("Enter the 'best before' time.");
        LocalDateTime now = LocalDateTime.now();
        if (l.expiryTime != null && !l.expiryTime.isAfter(now)) e.add("The expiry time must be in the future.");
        if (l.preparedAt != null && l.preparedAt.isAfter(now.plusMinutes(5))) e.add("The preparation time cannot be in the future.");
        if (l.preparedAt != null && l.expiryTime != null && !l.expiryTime.isAfter(l.preparedAt)) e.add("The expiry time must be after the preparation time.");
        if (!Web.len(l.pickupAddress, 5, 255)) e.add("Enter the pickup address.");
        if (!Web.len(l.city, 2, 60) || !Web.len(l.area, 2, 60)) e.add("Enter the city and area.");
        if (!Web.validPin(l.pincode)) e.add("Enter a valid 6-digit pin code.");
        if (l.remarks != null && l.remarks.length() > 255) e.add("Remarks can be at most 255 characters.");

        if (!e.isEmpty()) {
            q.setAttribute("errors", e);
            q.setAttribute("l", l);
            view(q, r, "donor/listing-form");
            return;
        }
        if (edit) {
            if (listings.update(l)) ok(q, "Listing updated."); else err(q, "This listing can no longer be edited.");
        } else {
            listings.insert(l);
            ok(q, "Your surplus food is now visible to verified NGOs nearby.");
        }
        go(q, r, "/donor");
    }
}
