package com.skillswap.concurrency;

import java.time.LocalDateTime;

/** Immutable booking request travelling through the BookingQueue. */
public class BookingRequest {
    /** Special "poison pill" object: tells the consumer that no more requests will come. */
    public static final BookingRequest POISON = new BookingRequest(0, 0, 0, null, 0, "END");

    private final int learnerId;
    private final int teacherId;
    private final int skillId;
    private final LocalDateTime slot;
    private final double hours;
    private final String label;

    public BookingRequest(int learnerId, int teacherId, int skillId, LocalDateTime slot, double hours, String label) {
        this.learnerId = learnerId;
        this.teacherId = teacherId;
        this.skillId = skillId;
        this.slot = slot;
        this.hours = hours;
        this.label = label;
    }

    public int getLearnerId() { return learnerId; }
    public int getTeacherId() { return teacherId; }
    public int getSkillId() { return skillId; }
    public LocalDateTime getSlot() { return slot; }
    public double getHours() { return hours; }
    public String getLabel() { return label; }
}
