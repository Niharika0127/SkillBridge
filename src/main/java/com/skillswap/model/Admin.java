package com.skillswap.model;

/** Moderator account: manages users, skills and views all bookings and reports. */
public class Admin extends User {
    public Admin(int id, String name, String email, String passwordHash, String department, String bio) {
        super(id, name, email, passwordHash, department, bio);
    }

    @Override
    public String getRole() { return "ADMIN"; }

    @Override
    public String describe() { return super.describe() + "  [ADMIN]"; }
}
