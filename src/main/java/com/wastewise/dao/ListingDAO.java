package com.wastewise.dao;

import com.wastewise.model.Listing;
import com.wastewise.util.DB;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** All listing / donation / safety-checklist database operations. */
public class ListingDAO {
    private static final String SEL =
        "SELECT l.listing_id, l.donor_id, l.food_name, l.food_type, l.quantity, l.unit, l.prepared_at, l.expiry_time, " +
        "l.pickup_address, l.city, l.area, l.pincode, l.remarks, l.status, dd.business_name, du.phone AS donor_phone, " +
        "d.donation_id, d.ngo_id, d.pickup_time, nd.ngo_name, nu.phone AS ngo_phone, " +
        "sc.cooked_today, sc.stored_properly, sc.clean_packing, sc.time_recorded, sc.quality_ok_at_pickup AS q_ok " +
        "FROM food_listings l " +
        "JOIN users du ON du.user_id=l.donor_id " +
        "JOIN donor_details dd ON dd.user_id=l.donor_id " +
        "LEFT JOIN donations d ON d.listing_id=l.listing_id " +
        "LEFT JOIN users nu ON nu.user_id=d.ngo_id " +
        "LEFT JOIN ngo_details nd ON nd.user_id=d.ngo_id " +
        "LEFT JOIN safety_checklists sc ON sc.donation_id=d.donation_id ";

    private static Boolean bool(ResultSet rs, String col) throws SQLException {
        boolean b = rs.getBoolean(col);
        return rs.wasNull() ? null : b;
    }

    private static Listing map(ResultSet rs) throws SQLException {
        Listing l = new Listing();
        l.id = rs.getInt("listing_id");
        l.donorId = rs.getInt("donor_id");
        l.donorName = rs.getString("business_name");
        l.donorPhone = rs.getString("donor_phone");
        l.foodName = rs.getString("food_name");
        l.foodType = rs.getString("food_type");
        l.quantity = rs.getBigDecimal("quantity").doubleValue();
        l.unit = rs.getString("unit");
        l.preparedAt = rs.getObject("prepared_at", LocalDateTime.class);
        l.expiryTime = rs.getObject("expiry_time", LocalDateTime.class);
        l.pickupAddress = rs.getString("pickup_address");
        l.city = rs.getString("city");
        l.area = rs.getString("area");
        l.pincode = rs.getString("pincode");
        l.remarks = rs.getString("remarks");
        l.status = rs.getString("status");
        int did = rs.getInt("donation_id");
        if (!rs.wasNull()) {
            l.donationId = did;
            l.ngoId = rs.getInt("ngo_id");
            l.ngoName = rs.getString("ngo_name");
            l.ngoPhone = rs.getString("ngo_phone");
            l.pickupTime = rs.getObject("pickup_time", LocalDateTime.class);
            l.cooked = bool(rs, "cooked_today");
            l.stored = bool(rs, "stored_properly");
            l.clean = bool(rs, "clean_packing");
            l.timeRecorded = bool(rs, "time_recorded");
            l.qualityOk = bool(rs, "q_ok");
        }
        return l;
    }

    private List<Listing> list(String where, Object... params) throws SQLException {
        List<Listing> out = new ArrayList<>();
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(SEL + where)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) { while (rs.next()) out.add(map(rs)); }
        }
        return out;
    }

    // ---------- queries ----------

    public Listing find(int id) throws SQLException {
        List<Listing> l = list("WHERE l.listing_id=?", id);
        return l.isEmpty() ? null : l.get(0);
    }

    public List<Listing> findForDonor(int donorId) throws SQLException {
        expireOverdue();
        return list("WHERE l.donor_id=? ORDER BY l.created_at DESC, l.listing_id DESC", donorId);
    }

    public List<Listing> findForNgo(int ngoId) throws SQLException {
        return list("WHERE d.ngo_id=? ORDER BY d.accepted_at DESC", ngoId);
    }

    public List<Listing> findAll() throws SQLException {
        expireOverdue();
        return list("ORDER BY l.created_at DESC, l.listing_id DESC LIMIT 300");
    }

    /** Unexpired, Available listings, filtered by city/area/pincode (blank = no filter), soonest expiry first. */
    public List<Listing> findAvailable(String city, String area, String pincode) throws SQLException {
        expireOverdue();
        StringBuilder w = new StringBuilder("WHERE l.status='Available' AND l.expiry_time>?");
        List<Object> p = new ArrayList<>();
        p.add(LocalDateTime.now());
        if (!city.isBlank()) { w.append(" AND LOWER(l.city) LIKE ?"); p.add("%" + city.toLowerCase() + "%"); }
        if (!area.isBlank()) { w.append(" AND LOWER(l.area) LIKE ?"); p.add("%" + area.toLowerCase() + "%"); }
        if (!pincode.isBlank()) { w.append(" AND l.pincode=?"); p.add(pincode); }
        w.append(" ORDER BY l.expiry_time ASC LIMIT 100");
        return list(w.toString(), p.toArray());
    }

    // ---------- donor actions ----------

    public int insert(Listing l) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO food_listings(donor_id,food_name,food_type,quantity,unit,prepared_at,expiry_time," +
                "pickup_address,city,area,pincode,remarks) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, l);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) { k.next(); return k.getInt(1); }
        }
    }

    private void bind(PreparedStatement ps, Listing l) throws SQLException {
        ps.setInt(1, l.donorId);
        ps.setString(2, l.foodName);
        ps.setString(3, l.foodType);
        ps.setDouble(4, l.quantity);
        ps.setString(5, l.unit);
        ps.setObject(6, l.preparedAt);
        ps.setObject(7, l.expiryTime);
        ps.setString(8, l.pickupAddress);
        ps.setString(9, l.city);
        ps.setString(10, l.area);
        ps.setString(11, l.pincode);
        ps.setString(12, l.remarks);
    }

    /** Edit is only allowed while the listing is still Available. */
    public boolean update(Listing l) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "UPDATE food_listings SET donor_id=?,food_name=?,food_type=?,quantity=?,unit=?,prepared_at=?,expiry_time=?," +
                "pickup_address=?,city=?,area=?,pincode=?,remarks=? WHERE listing_id=? AND donor_id=? AND status='Available'")) {
            bind(ps, l);
            ps.setInt(13, l.id);
            ps.setInt(14, l.donorId);
            return ps.executeUpdate() == 1;
        }
    }

    public boolean cancel(int listingId, int donorId) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int n;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE food_listings SET status='Cancelled' WHERE listing_id=? AND donor_id=? " +
                        "AND status IN ('Available','Accepted','Confirmed')")) {
                    ps.setInt(1, listingId); ps.setInt(2, donorId);
                    n = ps.executeUpdate();
                }
                if (n == 1) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE donations SET status='Cancelled' WHERE listing_id=? AND status<>'Completed'")) {
                        ps.setInt(1, listingId);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return n == 1;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    public boolean confirm(int listingId, int donorId) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int n;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE food_listings SET status='Confirmed' WHERE listing_id=? AND donor_id=? AND status='Accepted'")) {
                    ps.setInt(1, listingId); ps.setInt(2, donorId);
                    n = ps.executeUpdate();
                }
                if (n == 1) {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE donations SET status='Confirmed' WHERE listing_id=?")) {
                        ps.setInt(1, listingId);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return n == 1;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    /** Saves the donor's part of the food-safety checklist (only on an accepted/confirmed donation). */
    public boolean saveDonorChecklist(int listingId, int donorId, boolean cooked, boolean stored,
                                      boolean clean, boolean timeRec) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO safety_checklists(donation_id,cooked_today,stored_properly,clean_packing,time_recorded) " +
                "SELECT d.donation_id,?,?,?,? FROM donations d JOIN food_listings l ON l.listing_id=d.listing_id " +
                "WHERE l.listing_id=? AND l.donor_id=? AND l.status IN ('Accepted','Confirmed') " +
                "ON DUPLICATE KEY UPDATE cooked_today=VALUES(cooked_today), stored_properly=VALUES(stored_properly), " +
                "clean_packing=VALUES(clean_packing), time_recorded=VALUES(time_recorded)")) {
            ps.setBoolean(1, cooked); ps.setBoolean(2, stored); ps.setBoolean(3, clean); ps.setBoolean(4, timeRec);
            ps.setInt(5, listingId); ps.setInt(6, donorId);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------- NGO actions ----------

    /**
     * Atomically accepts a listing. The conditional UPDATE guarantees that only one NGO can win,
     * even if two accept at the same instant (FR17). Pickup must be before the expiry time (FR18).
     */
    public boolean accept(int listingId, int ngoId, LocalDateTime pickup) throws SQLException {
        LocalDateTime now = LocalDateTime.now();
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int n;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE food_listings SET status='Accepted' WHERE listing_id=? AND status='Available' " +
                        "AND expiry_time>? AND expiry_time>?")) {
                    ps.setInt(1, listingId); ps.setObject(2, now); ps.setObject(3, pickup);
                    n = ps.executeUpdate();
                }
                if (n == 1) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO donations(listing_id,ngo_id,pickup_time,accepted_at,status) VALUES(?,?,?,?,'Accepted')")) {
                        ps.setInt(1, listingId); ps.setInt(2, ngoId); ps.setObject(3, pickup); ps.setObject(4, now);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return n == 1;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    /** NGO withdraws: the food goes back to Available for other NGOs. */
    public boolean withdraw(int listingId, int ngoId) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int n;
                try (PreparedStatement ps = c.prepareStatement(
                        "DELETE FROM donations WHERE listing_id=? AND ngo_id=? AND status IN ('Accepted','Confirmed')")) {
                    ps.setInt(1, listingId); ps.setInt(2, ngoId);
                    n = ps.executeUpdate();
                }
                if (n == 1) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE food_listings SET status='Available' WHERE listing_id=? AND status IN ('Accepted','Confirmed')")) {
                        ps.setInt(1, listingId);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return n == 1;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    /** NGO inspects the food at pickup and finds it unsafe: donation is cancelled, listing closed. */
    public boolean rejectUnsafe(int listingId, int ngoId, String remarks) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int n;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE donations SET status='Cancelled' WHERE listing_id=? AND ngo_id=? AND status IN ('Accepted','Confirmed')")) {
                    ps.setInt(1, listingId); ps.setInt(2, ngoId);
                    n = ps.executeUpdate();
                }
                if (n == 1) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE food_listings SET status='Cancelled' WHERE listing_id=?")) {
                        ps.setInt(1, listingId);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO safety_checklists(donation_id,quality_ok_at_pickup,remarks) " +
                            "SELECT donation_id,0,? FROM donations WHERE listing_id=? " +
                            "ON DUPLICATE KEY UPDATE quality_ok_at_pickup=0, remarks=VALUES(remarks)")) {
                        ps.setString(1, remarks); ps.setInt(2, listingId);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return n == 1;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    /**
     * Completes a donation. Server-side rules: it must be Confirmed, the donor checklist must be fully ticked,
     * and the food must still be within its expiry time.
     */
    public boolean complete(int listingId, int ngoId, String remarks) throws SQLException {
        LocalDateTime now = LocalDateTime.now();
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int n;
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE food_listings l JOIN donations d ON d.listing_id=l.listing_id " +
                        "JOIN safety_checklists sc ON sc.donation_id=d.donation_id " +
                        "SET l.status='Completed' WHERE l.listing_id=? AND d.ngo_id=? AND l.status='Confirmed' " +
                        "AND l.expiry_time>=? AND sc.cooked_today=1 AND sc.stored_properly=1 " +
                        "AND sc.clean_packing=1 AND sc.time_recorded=1")) {
                    ps.setInt(1, listingId); ps.setInt(2, ngoId); ps.setObject(3, now);
                    n = ps.executeUpdate();
                }
                if (n == 1) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE donations SET status='Completed', completed_at=? WHERE listing_id=?")) {
                        ps.setObject(1, now); ps.setInt(2, listingId);
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE safety_checklists SET quality_ok_at_pickup=1, remarks=? " +
                            "WHERE donation_id=(SELECT donation_id FROM donations WHERE listing_id=?)")) {
                        ps.setString(1, remarks); ps.setInt(2, listingId);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return n == 1;
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    // ---------- system ----------

    /** FR16: marks every Available listing whose expiry time has passed as Expired. */
    public int expireOverdue() throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "UPDATE food_listings SET status='Expired' WHERE status='Available' AND expiry_time<=?")) {
            ps.setObject(1, LocalDateTime.now());
            return ps.executeUpdate();
        }
    }
}
