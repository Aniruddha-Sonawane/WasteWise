package com.wastewise.model;

import java.io.Serializable;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    public int id;
    public String name, email, phone, role, address, city, area, pincode, status;
    public String businessName, businessType;          // donors
    public String ngoName, registrationNo;             // NGOs
    public int peopleServed;
    public boolean verified;
    public String createdAt;

    /** Name shown in the UI: business name, NGO name or personal name. */
    public String displayName() {
        if ("Donor".equals(role) && businessName != null) return businessName;
        if ("NGO".equals(role) && ngoName != null) return ngoName;
        return name;
    }
}
