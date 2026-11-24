package com.skillswap.model;

import java.time.LocalDateTime;

/**
 * Abstract base class for every account (ABSTRACTION + INHERITANCE).
 * Student and Admin extend it. Fields are PRIVATE (ENCAPSULATION); outside code uses getters/setters.
 * Input validation is done by InputValidator (called from UserService) before values reach the setters.
 */
public abstract class User {
    private int id;
    private String name;
    private String email;
    private final String passwordHash;
    private String department;
    private String bio;
    private LocalDateTime createdAt;

    protected User(int id, String name, String email, String passwordHash, String department, String bio) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
        this.department = department;
        this.bio = bio;
    }

    /** Each subclass states its own role (used for the DB 'role' column and for menus). */
    public abstract String getRole();

    /** One-line description; subclasses OVERRIDE it (POLYMORPHISM). */
    public String describe() {
        return String.format("#%-3d %-15s %-28s %s", id, name, email, department);
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }
    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
