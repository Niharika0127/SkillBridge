package com.skillswap.model;

import java.time.LocalDateTime;

/** One chat message between two users, optionally linked to a booking (bookingId may be null). */
public class Message {
    private int id;
    private final int senderId;
    private final int receiverId;
    private final Integer bookingId;    // nullable -> wrapper type needed
    private final String body;
    private LocalDateTime sentAt;
    private String senderName;          // display only
    private String receiverName;        // display only

    public Message(int id, int senderId, int receiverId, Integer bookingId, String body) {
        this.id = id;
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.bookingId = bookingId;
        this.body = body;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getSenderId() { return senderId; }
    public int getReceiverId() { return receiverId; }
    public Integer getBookingId() { return bookingId; }
    public String getBody() { return body; }
    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }
    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }
    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }
}
