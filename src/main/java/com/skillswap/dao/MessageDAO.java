package com.skillswap.dao;

import com.skillswap.database.DBConnection;
import com.skillswap.model.Message;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** DAO for the messages table (chat messages and system notifications). */
public class MessageDAO {
    private static final String SELECT =
            "SELECT m.message_id, m.sender_id, su.name AS sender_name, m.receiver_id, ru.name AS receiver_name, "
          + "m.booking_id, m.body, m.sent_at FROM messages m "
          + "JOIN users su ON m.sender_id = su.user_id JOIN users ru ON m.receiver_id = ru.user_id ";

    /** Normal insert: opens its own connection. */
    public int insert(Message m) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            return insert(con, m);
        }
    }

    /**
     * Insert using a connection supplied by the caller. BookingDAO uses this so that the message INSERT
     * and the booking UPDATE belong to the SAME TRANSACTION.
     */
    public int insert(Connection con, Message m) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, receiver_id, booking_id, body) VALUES (?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, m.getSenderId());
            ps.setInt(2, m.getReceiverId());
            if (m.getBookingId() == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, m.getBookingId());
            }
            ps.setString(4, m.getBody());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : 0;
            }
        }
    }

    public List<Message> findForUser(int userId) throws SQLException {
        String sql = SELECT + "WHERE m.sender_id = ? OR m.receiver_id = ? ORDER BY m.sent_at, m.message_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            return readAll(ps);
        }
    }

    public List<Message> findConversation(int userA, int userB) throws SQLException {
        String sql = SELECT + "WHERE (m.sender_id = ? AND m.receiver_id = ?) OR (m.sender_id = ? AND m.receiver_id = ?) "
                   + "ORDER BY m.sent_at, m.message_id";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userA);
            ps.setInt(2, userB);
            ps.setInt(3, userB);
            ps.setInt(4, userA);
            return readAll(ps);
        }
    }

    public int countForBooking(int bookingId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM messages WHERE booking_id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, bookingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<Message> readAll(PreparedStatement ps) throws SQLException {
        List<Message> list = new ArrayList<>();
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                int bookingValue = rs.getInt("booking_id");
                Integer bookingId = rs.wasNull() ? null : Integer.valueOf(bookingValue);
                Message m = new Message(rs.getInt("message_id"), rs.getInt("sender_id"),
                        rs.getInt("receiver_id"), bookingId, rs.getString("body"));
                m.setSenderName(rs.getString("sender_name"));
                m.setReceiverName(rs.getString("receiver_name"));
                Timestamp ts = rs.getTimestamp("sent_at");
                if (ts != null) {
                    m.setSentAt(ts.toLocalDateTime());
                }
                list.add(m);
            }
        }
        return list;
    }
}
