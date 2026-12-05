package com.wastewise.dao;

import com.wastewise.model.User;
import com.wastewise.util.DB;
import com.wastewise.util.PasswordUtil;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UserDAO {
    private static final String SEL =
        "SELECT u.*, dd.business_name, dd.business_type, nd.ngo_name, nd.registration_no, nd.people_served, nd.verified " +
        "FROM users u LEFT JOIN donor_details dd ON dd.user_id=u.user_id " +
        "LEFT JOIN ngo_details nd ON nd.user_id=u.user_id ";

    private static User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getInt("user_id");
        u.name = rs.getString("name");
        u.email = rs.getString("email");
        u.phone = rs.getString("phone");
        u.role = rs.getString("role");
        u.address = rs.getString("address");
        u.city = rs.getString("city");
        u.area = rs.getString("area");
        u.pincode = rs.getString("pincode");
        u.status = rs.getString("status");
        u.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        u.businessName = rs.getString("business_name");
        u.businessType = rs.getString("business_type");
        u.ngoName = rs.getString("ngo_name");
        u.registrationNo = rs.getString("registration_no");
        u.peopleServed = rs.getInt("people_served");
        u.verified = rs.getBoolean("verified");
        return u;
    }

    public boolean emailExists(String email) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement("SELECT 1 FROM users WHERE email=?")) {
            ps.setString(1, email.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
        }
    }

    public boolean adminExists() throws SQLException {
        try (Connection c = DB.get(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT 1 FROM users WHERE role='Admin' LIMIT 1")) {
            return rs.next();
        }
    }

    /** Creates the user and its role-specific details in one transaction. NGOs start as Pending. */
    public int create(User u, String password) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                int id;
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO users(name,email,password_hash,phone,role,address,city,area,pincode,status) VALUES(?,?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, u.name);
                    ps.setString(2, u.email.toLowerCase());
                    ps.setString(3, PasswordUtil.hash(password));
                    ps.setString(4, u.phone);
                    ps.setString(5, u.role);
                    ps.setString(6, u.address);
                    ps.setString(7, u.city);
                    ps.setString(8, u.area);
                    ps.setString(9, u.pincode);
                    ps.setString(10, "NGO".equals(u.role) ? "Pending" : "Active");
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) { k.next(); id = k.getInt(1); }
                }
                if ("Donor".equals(u.role)) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO donor_details(user_id,business_name,business_type) VALUES(?,?,?)")) {
                        ps.setInt(1, id); ps.setString(2, u.businessName); ps.setString(3, u.businessType);
                        ps.executeUpdate();
                    }
                } else if ("NGO".equals(u.role)) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO ngo_details(user_id,ngo_name,registration_no,people_served,verified) VALUES(?,?,?,?,0)")) {
                        ps.setInt(1, id); ps.setString(2, u.ngoName); ps.setString(3, u.registrationNo);
                        ps.setInt(4, u.peopleServed);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return id;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Returns the user if credentials match, otherwise null. */
    public User login(String email, String password) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(SEL + "WHERE u.email=?")) {
            ps.setString(1, email.toLowerCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) { PasswordUtil.verify(password, "AAAAAAAAAAAAAAAAAAAAAA==$x"); return null; }
                return PasswordUtil.verify(password, rs.getString("password_hash")) ? map(rs) : null;
            }
        }
    }

    public User findById(int id) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(SEL + "WHERE u.user_id=?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? map(rs) : null; }
        }
    }

    public List<User> findAll() throws SQLException {
        return query(SEL + "ORDER BY FIELD(u.role,'Admin','NGO','Donor'), u.user_id DESC LIMIT 500");
    }

    public List<User> pendingNgos() throws SQLException {
        return query(SEL + "WHERE u.role='NGO' AND u.status='Pending' ORDER BY u.user_id");
    }

    private List<User> query(String sql) throws SQLException {
        List<User> list = new ArrayList<>();
        try (Connection c = DB.get(); Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public void verifyNgo(int userId, boolean approve) throws SQLException {
        try (Connection c = DB.get()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE users SET status=? WHERE user_id=? AND role='NGO'")) {
                    ps.setString(1, approve ? "Active" : "Rejected");
                    ps.setInt(2, userId);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = c.prepareStatement("UPDATE ngo_details SET verified=? WHERE user_id=?")) {
                    ps.setBoolean(1, approve);
                    ps.setInt(2, userId);
                    ps.executeUpdate();
                }
                c.commit();
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    public void block(int userId) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "UPDATE users SET status='Blocked' WHERE user_id=? AND role<>'Admin'")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    public void unblock(int userId) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "UPDATE users u LEFT JOIN ngo_details n ON n.user_id=u.user_id " +
                "SET u.status = CASE WHEN u.role='NGO' AND COALESCE(n.verified,0)=0 THEN 'Pending' ELSE 'Active' END " +
                "WHERE u.user_id=? AND u.status='Blocked'")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }

    /** @return false if the user has history (listings/donations) and cannot be removed. */
    public boolean remove(int userId) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement(
                "DELETE FROM users WHERE user_id=? AND role<>'Admin'")) {
            ps.setInt(1, userId);
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException e) {
            return false;
        }
    }

    public String statusOf(int userId) throws SQLException {
        try (Connection c = DB.get(); PreparedStatement ps = c.prepareStatement("SELECT status FROM users WHERE user_id=?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getString(1) : null; }
        }
    }
}
