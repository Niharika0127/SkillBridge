package com.skillswap.model;

/** One skill in the catalogue, e.g. Java (Programming). */
public class Skill {
    private int id;
    private final String name;
    private final String category;

    public Skill(int id, String name, String category) {
        this.id = id;
        this.name = name;
        this.category = category;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public String getCategory() { return category; }

    @Override
    public String toString() { return String.format("#%-3d %-20s (%s)", id, name, category); }
}
