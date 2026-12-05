package com.wastewise.web;

import com.wastewise.dao.ListingDAO;
import com.wastewise.dao.UserDAO;
import com.wastewise.model.User;
import com.wastewise.util.*;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.concurrent.*;

/** On start-up: waits for the database, creates tables, seeds the admin, schedules the expiry job. */
@WebListener
public class AppInit implements ServletContextListener {
    private ScheduledExecutorService scheduler;

    @Override
    public void contextInitialized(ServletContextEvent e) {
        try {
            DB.init();
            waitForDb(e);
            runSchema();
            seedAdmin(e);
        } catch (Exception ex) {
            e.getServletContext().log("WasteWise start-up failed", ex);
            throw new IllegalStateException(ex);
        }
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "wastewise-expiry");
            t.setDaemon(true);
            return t;
        });
        ListingDAO dao = new ListingDAO();
        scheduler.scheduleWithFixedDelay(() -> {
            try {
                int n = dao.expireOverdue();
                if (n > 0) e.getServletContext().log("Expired " + n + " overdue listing(s)");
            } catch (Exception ex) { e.getServletContext().log("Expiry job failed", ex); }
        }, 30, 60, TimeUnit.SECONDS);
    }

    @Override
    public void contextDestroyed(ServletContextEvent e) {
        if (scheduler != null) scheduler.shutdownNow();
        DB.close();
    }

    private void waitForDb(ServletContextEvent e) throws Exception {
        Exception last = null;
        for (int i = 0; i < 30; i++) {
            try (Connection c = DB.get()) { return; }
            catch (Exception ex) { last = ex; e.getServletContext().log("Waiting for database... " + ex.getMessage()); Thread.sleep(2000); }
        }
        throw last;
    }

    private void runSchema() throws Exception {
        try (InputStream in = AppInit.class.getResourceAsStream("/schema.sql")) {
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection c = DB.get(); Statement st = c.createStatement()) {
                for (String part : sql.split(";\\s*\\n")) {
                    if (!part.isBlank()) st.execute(part);
                }
            }
        }
    }

    private void seedAdmin(ServletContextEvent e) throws Exception {
        UserDAO dao = new UserDAO();
        if (dao.adminExists()) return;
        User a = new User();
        a.name = "Administrator";
        a.email = Config.get("ADMIN_EMAIL", "admin@wastewise.local");
        a.phone = "9999999999";
        a.role = "Admin";
        a.address = "WasteWise HQ";
        a.city = "Pune"; a.area = "Admin"; a.pincode = "411001";
        dao.create(a, Config.get("ADMIN_PASSWORD", "Admin@123"));
        e.getServletContext().log("Seeded admin account: " + a.email);
    }
}
