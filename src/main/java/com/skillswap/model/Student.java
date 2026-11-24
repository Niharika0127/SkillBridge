package com.skillswap.model;

/** A student who can teach and/or learn skills. The rating is calculated from stored reviews. */
public class Student extends User {
    private double averageRating;   // 0.0 when there are no reviews
    private int reviewCount;

    public Student(int id, String name, String email, String passwordHash, String department, String bio) {
        super(id, name, email, passwordHash, department, bio);
    }

    @Override
    public String getRole() { return "STUDENT"; }

    @Override
    public String describe() {
        return super.describe() + "  rating: " + ratingText();
    }

    public String ratingText() {
        return reviewCount == 0 ? "n/a" : String.format("%.1f (%d review%s)", averageRating, reviewCount, reviewCount == 1 ? "" : "s");
    }

    public double getAverageRating() { return averageRating; }
    public void setAverageRating(double averageRating) { this.averageRating = averageRating; }
    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
}
