package com.skillswap.dao;

import com.skillswap.database.DBConnection;
import com.skillswap.model.Booking;
import com.skillswap.model.BookingStatus;
import com.skillswap.model.Message;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** DAO for the bookings table, including the TRANSACTION that changes status + writes a notification. */
public class BookingDAO {
    private final MessageDAO messageDAO = new MessageDAO();

    private static final String SELECT =
            "SELECT b.booking_id, b.teacher_id, b.learner_id, b.skill_id, b.scheduled_at, b.duration_hours, b.status, b.meeting_link, "
          + "t.name AS teacher_name, l.name AS learner_name, s.skill_name "
          + "FROM bookings b JOIN users t ON b.teacher_id = t.user_id "
          + "JOIN users l ON b.learner_id = l.user_id JOIN skills s ON b.skill_id = s.skill_id ";

    public int insert(Booking b) throws SQLException {
        String sql = "INSERT INTO bookings (teacher_id, learner_id, skill_id, scheduled_at, duration_hours, status) "
                   + "VALUES (?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, b.getTeacherId());
            ps.setInt(2, b.getLearnerId());
            ps.setInt(3, b.getSkillId());
            ps.setTimestamp(4, Timestamp.valueOf(b.getScheduledAt()));
            ps.setDouble(5, b.getDurationHours());          // auto-unboxing Double -> double
            ps.setString(6, b.getStatus().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
            throw new SQLException("No generated key returned for booking.");
        }
    }

    public List<Booking> findAll() throws SQLException {
        List<Booking> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + "ORDER BY b.booking_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Booking findById(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + "WHERE b.booking_id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /**
     * TRANSACTION: two steps that must succeed or fail TOGETHER
     *   step 1: UPDATE bookings SET status = ?
     *   step 2: INSERT a notification row into messages
     * autoCommit is switched off, so nothing is permanent until commit(). If ANY step throws,
     * rollback() undoes step 1 as well. simulateFailure lets the demo force a failure after step 1.
     */
    public void updateStatusWithNotification(int bookingId, BookingStatus newStatus,
                                             Message notification, boolean simulateFailure) throws SQLException {
        String updateSql = "UPDATE bookings SET status = ? WHERE booking_id = ?";
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);                       // begin transaction
            try (PreparedStatement ps = con.prepareStatement(updateSql)) {
                ps.setString(1, newStatus.name());
                ps.setInt(2, bookingId);
                if (ps.executeUpdate() != 1) {              // step 1
                    throw new SQLException("Booking #" + bookingId + " not found.");
                }
                if (simulateFailure) {
                    throw new SQLException("Simulated failure AFTER step 1 (status already updated inside the transaction).");
                }
                messageDAO.insert(con, notification);       // step 2 (same connection!)
                con.commit();                               // make both steps permanent
            } catch (SQLException e) {
                con.rollback();                             // undo everything done since setAutoCommit(false)
                throw e;
            }
        }
    }

    /** Save a Meet link only when the caller is the teacher and the booking is confirmed. */
    public void updateMeetingLink(int bookingId, int teacherId, String meetingLink) throws SQLException {
        String sql = "UPDATE bookings SET meeting_link = ? "
                   + "WHERE booking_id = ? AND teacher_id = ? AND status = 'CONFIRMED'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, meetingLink);
            ps.setInt(2, bookingId);
            ps.setInt(3, teacherId);
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Meeting link was not saved. Check that this is your confirmed booking.");
            }
        }
    }

    private Booking mapRow(ResultSet rs) throws SQLException {
        Booking b = new Booking(rs.getInt("booking_id"), rs.getInt("teacher_id"), rs.getInt("learner_id"),
                rs.getInt("skill_id"), rs.getTimestamp("scheduled_at").toLocalDateTime(),
                Double.valueOf(rs.getDouble("duration_hours")), BookingStatus.valueOf(rs.getString("status")));
        b.setTeacherName(rs.getString("teacher_name"));
        b.setLearnerName(rs.getString("learner_name"));
        b.setSkillName(rs.getString("skill_name"));
        b.setMeetingLink(rs.getString("meeting_link"));
        return b;
    }
}
