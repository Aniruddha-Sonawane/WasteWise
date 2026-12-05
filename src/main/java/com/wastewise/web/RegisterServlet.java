package com.wastewise.web;

import com.wastewise.dao.UserDAO;
import com.wastewise.model.User;
import com.wastewise.util.Web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.util.*;

@WebServlet("/register")
public class RegisterServlet extends BaseServlet {
    public static final List<String> TYPES = List.of("Restaurant", "Hotel", "Hostel", "Canteen", "Caterer", "Marriage Hall", "Other");
    private final UserDAO users = new UserDAO();

    @Override protected void get(HttpServletRequest q, HttpServletResponse r) throws Exception {
        User u = me(q);
        if (u != null) { go(q, r, home(u)); return; }
        q.setAttribute("type", "ngo".equals(q.getParameter("type")) ? "ngo" : "donor");
        view(q, r, "register");
    }

    @Override protected void post(HttpServletRequest q, HttpServletResponse r) throws Exception {
        boolean ngo = "ngo".equals(p(q, "type"));
        q.setAttribute("type", ngo ? "ngo" : "donor");
        User u = new User();
        u.role = ngo ? "NGO" : "Donor";
        u.name = p(q, "name");
        u.email = p(q, "email").toLowerCase();
        u.phone = p(q, "phone").replace(" ", "");
        u.address = p(q, "address");
        u.city = p(q, "city");
        u.area = p(q, "area");
        u.pincode = p(q, "pincode");
        String pw = q.getParameter("password") == null ? "" : q.getParameter("password");

        List<String> e = new ArrayList<>();
        if (!Web.len(u.name, 2, 100)) e.add("Contact person name must be 2-100 characters.");
        if (!Web.validEmail(u.email)) e.add("Enter a valid e-mail address.");
        if (!Web.validPhone(u.phone)) e.add("Enter a valid 10-digit Indian mobile number.");
        if (!Web.len(u.address, 5, 255)) e.add("Enter the full address (at least 5 characters).");
        if (!Web.len(u.city, 2, 60)) e.add("Enter the city.");
        if (!Web.len(u.area, 2, 60)) e.add("Enter the area / locality.");
        if (!Web.validPin(u.pincode)) e.add("Enter a valid 6-digit pin code.");
        if (pw.length() < 8 || !pw.matches(".*[A-Za-z].*") || !pw.matches(".*[0-9].*"))
            e.add("Password must be at least 8 characters and contain letters and digits.");
        if (!pw.equals(q.getParameter("confirm"))) e.add("Passwords do not match.");
        if (ngo) {
            u.ngoName = p(q, "orgName");
            u.registrationNo = p(q, "regNo");
            try { u.peopleServed = Integer.parseInt(p(q, "peopleServed")); } catch (NumberFormatException ex) { u.peopleServed = -1; }
            if (!Web.len(u.ngoName, 2, 120)) e.add("Enter the organisation name.");
            if (!Web.len(u.registrationNo, 3, 40)) e.add("Enter the registration number.");
            if (u.peopleServed < 0 || u.peopleServed > 1_000_000) e.add("Enter the approximate number of people served.");
        } else {
            u.businessName = p(q, "orgName");
            u.businessType = p(q, "businessType");
            if (!Web.len(u.businessName, 2, 120)) e.add("Enter the business name.");
            if (!TYPES.contains(u.businessType)) e.add("Select a business type.");
        }
        if (e.isEmpty() && users.emailExists(u.email)) e.add("An account with this e-mail already exists.");
        if (!e.isEmpty()) { q.setAttribute("errors", e); view(q, r, "register"); return; }

        try {
            users.create(u, pw);
        } catch (java.sql.SQLIntegrityConstraintViolationException dup) {
            q.setAttribute("errors", List.of("An account with this e-mail already exists."));
            view(q, r, "register");
            return;
        }
        ok(q, ngo ? "Registration received. You can log in once the administrator verifies your organisation."
                  : "Registration successful. Please log in.");
        go(q, r, "/login");
    }
}
