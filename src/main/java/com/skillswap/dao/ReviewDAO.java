package com.skillswap.dao;

import com.skillswap.database.DBConnection;
import com.skillswap.model.Review;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** DAO for the reviews table. */
public class ReviewDAO {
    private static final String SELECT =
            "SELECT r.review_id, r.booking_id, r.reviewer_id, u.name AS reviewer_name, s.skill_name, "
          + "r.rating, r.comment_text, r.created_at FROM reviews r "
          + "JOIN bookings b ON r.booking_id = b.booking_id "
          + "JOIN users u ON r.reviewer_id = u.user_id JOIN skills s ON b.skill_id = s.skill_id ";

    public int insert(Review r) throws SQLException {
        String sql = "INSERT INTO reviews (booking_id, reviewer_id, rating, comment_text) VALUES (?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getBookingId());
            ps.setInt(2, r.getReviewerId());
            ps.setInt(3, r.getRating());
            ps.setString(4, r.getComment());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("No generated key returned for review.");
        }
    }

    public boolean existsForBooking(int bookingId) throws SQLException {
        String sql = "SELECT 1 FROM reviews WHERE booking_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Reviews received by a teacher. */
    public List<Review> findByTeacher(int teacherId) throws SQLException {
        return query(SELECT + "WHERE b.teacher_id = ? ORDER BY r.review_id DESC", teacherId);
    }

    /** Reviews written by a learner. */
    public List<Review> findByReviewer(int reviewerId) throws SQLException {
        return query(SELECT + "WHERE r.reviewer_id = ? ORDER BY r.review_id DESC", reviewerId);
    }

    private List<Review> query(String sql, int id) throws SQLException {
        List<Review> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Review r = new Review(rs.getInt("review_id"), rs.getInt("booking_id"), rs.getInt("reviewer_id"),
                            Integer.valueOf(rs.getInt("rating")), rs.getString("comment_text"));
                    r.setReviewerName(rs.getString("reviewer_name"));
                    r.setSkillName(rs.getString("skill_name"));
                    Timestamp ts = rs.getTimestamp("created_at");
                    if (ts != null) {
                        r.setCreatedAt(ts.toLocalDateTime());
                    }
                    list.add(r);
                }
            }
        }
        return list;
    }
}
