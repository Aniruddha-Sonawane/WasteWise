package com.wastewise.model;

import com.wastewise.util.Web;
import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;

/** A food listing, optionally joined with its donation and safety-checklist data. */
public class Listing implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id, donorId;
    public String donorName, donorPhone, foodName, foodType, unit, pickupAddress, city, area, pincode, remarks, status;
    public double quantity;
    public LocalDateTime preparedAt, expiryTime;
    // donation
    public Integer donationId, ngoId;
    public String ngoName, ngoPhone;
    public LocalDateTime pickupTime;
    // checklist
    public Boolean cooked, stored, clean, timeRecorded, qualityOk;

    public String qtyFmt() {
        return (quantity == Math.rint(quantity) ? String.valueOf((long) quantity) : String.valueOf(quantity)) + " " + unit;
    }
    public String expiryFmt() { return Web.fmt(expiryTime); }
    public String preparedFmt() { return Web.fmt(preparedAt); }
    public String pickupFmt() { return Web.fmt(pickupTime); }

    public long minutesLeft() { return Duration.between(LocalDateTime.now(), expiryTime).toMinutes(); }
    public boolean urgent() { return minutesLeft() < 120; }

    public String remaining() {
        long m = minutesLeft();
        if (m <= 0) return "Expired";
        if (m < 60) return m + "m left";
        if (m < 1440) return (m / 60) + "h " + (m % 60) + "m left";
        return (m / 1440) + "d " + ((m % 1440) / 60) + "h left";
    }
    /** True once an NGO has accepted: contact details and exact address become visible. */
    public boolean accepted() { return "Accepted".equals(status) || "Confirmed".equals(status) || "Completed".equals(status); }
    public boolean donorChecklistDone() {
        return Boolean.TRUE.equals(cooked) && Boolean.TRUE.equals(stored)
                && Boolean.TRUE.equals(clean) && Boolean.TRUE.equals(timeRecorded);
    }
}
