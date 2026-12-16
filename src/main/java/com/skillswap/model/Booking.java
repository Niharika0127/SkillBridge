package com.skillswap.model;

import java.time.LocalDateTime;

/** One learner's request to learn one skill from one teacher at one time slot. */
public class Booking {
    private int id;
    private final int teacherId;
    private final int learnerId;
    private final int skillId;
    private final LocalDateTime scheduledAt;
    private final Double durationHours;    // wrapper class (Double) used on purpose
    private BookingStatus status;
    // Display-only fields filled from JOINs / services
    private String teacherName;
    private String learnerName;
    private String skillName;
    private String meetingLink;

    public Booking(int id, int teacherId, int learnerId, int skillId,
                   LocalDateTime scheduledAt, Double durationHours, BookingStatus status) {
        this.id = id;
        this.teacherId = teacherId;
        this.learnerId = learnerId;
        this.skillId = skillId;
        this.scheduledAt = scheduledAt;
        this.durationHours = durationHours;
        this.status = status;
    }

    /** Active = still occupies the learner's "one active booking per skill" allowance. */
    public boolean isActive() {
        return status == BookingStatus.REQUESTED || status == BookingStatus.CONFIRMED;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getTeacherId() { return teacherId; }
    public int getLearnerId() { return learnerId; }
    public int getSkillId() { return skillId; }
    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public Double getDurationHours() { return durationHours; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public String getTeacherName() { return teacherName; }
    public void setTeacherName(String teacherName) { this.teacherName = teacherName; }
    public String getLearnerName() { return learnerName; }
    public void setLearnerName(String learnerName) { this.learnerName = learnerName; }
    public String getSkillName() { return skillName; }
    public void setSkillName(String skillName) { this.skillName = skillName; }
    public String getMeetingLink() { return meetingLink; }
    public void setMeetingLink(String meetingLink) { this.meetingLink = meetingLink; }
}
