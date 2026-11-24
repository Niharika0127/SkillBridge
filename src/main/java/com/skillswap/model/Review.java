package com.skillswap.model;

import java.time.LocalDateTime;

/** A 1-5 rating plus comment attached to exactly one COMPLETED booking. */
public class Review {
    private int id;
    private final int bookingId;
    private final int reviewerId;
    private final Integer rating;      // wrapper class
    private final String comment;
    private LocalDateTime createdAt;
    private String reviewerName;       // display only
    private String skillName;          // display only

    public Review(int id, int bookingId, int reviewerId, Integer rating, String comment) {
        this.id = id;
        this.bookingId = bookingId;
        this.reviewerId = reviewerId;
        this.rating = rating;
        this.comment = comment;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getBookingId() { return bookingId; }
    public int getReviewerId() { return reviewerId; }
    public Integer getRating() { return rating; }
    public String getComment() { return comment; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getReviewerName() { return reviewerName; }
    public void setReviewerName(String reviewerName) { this.reviewerName = reviewerName; }
    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }
}
