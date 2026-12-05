package com.wastewise.dao;

import com.wastewise.model.Stats;
import com.wastewise.util.DB;
import java.sql.*;
import java.time.LocalDateTime;

/** Impact-dashboard figures. Assumption: 1 kg of cooked food is about 4 meals. */
public class StatsDAO {
    public Stats global() throws SQLException { return compute(null, 0); }
    public Stats forDonor(int donorId) throws SQLException { return compute("l.donor_id", donorId); }
    public Stats forNgo(int ngoId) throws SQLException { return compute("d.ngo_id", ngoId); }

    private Stats compute(String scopeCol, int id) throws SQLException {   // scopeCol is an internal constant
        Stats s = new Stats();
        String sql = "SELECT COUNT(*) n, " +
            "COALESCE(SUM(CASE WHEN l.unit='kg' THEN l.quantity*4 ELSE l.quantity END),0) meals, " +
            "COALESCE(SUM(CASE WHEN l.unit='kg' THEN l.quantity ELSE 0 END),0) kg, " +
            "COALESCE(SUM(CASE WHEN l.unit='servings' THEN l.quantity ELSE 0 END),0) servings " +
            "FROM donations d JOIN food_listings l ON l.listing_id=d.listing_id WHERE d.status='Completed'" +
            (scopeCol == null ? "" : " AND " + scopeCol + "=?");
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (scopeCol != null) ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                s.donations = rs.getLong("n");
                s.meals = rs.getDouble("meals");
                s.kg = rs.getDouble("kg");
                s.servings = rs.getDouble("servings");
            }
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(
                    "SELECT (SELECT COUNT(*) FROM users WHERE role='Donor' AND status='Active') donors, " +
                    "(SELECT COUNT(*) FROM users WHERE role='NGO' AND status='Active') ngos")) {
                rs.next();
                s.activeDonors = rs.getInt("donors");
                s.activeNgos = rs.getInt("ngos");
            }
            try (PreparedStatement p2 = c.prepareStatement(
                    "SELECT COUNT(*) FROM food_listings WHERE status='Available' AND expiry_time>?")) {
                p2.setObject(1, LocalDateTime.now());
                try (ResultSet rs = p2.executeQuery()) { rs.next(); s.openListings = rs.getInt(1); }
            }
        }
        return s;
    }
}
