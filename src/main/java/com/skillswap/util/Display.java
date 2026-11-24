package com.skillswap.util;

import com.skillswap.model.Booking;
import com.skillswap.model.Message;
import com.skillswap.model.Review;
import com.skillswap.model.Student;

/** Small helpers that keep console formatting in one place. */
public final class Display {
    private static final int WIDTH = 60;

    private Display() { }

    public static void banner(String title) {
        System.out.println();
        System.out.println("=".repeat(WIDTH));
        int pad = Math.max(0, (WIDTH - title.length()) / 2);
        System.out.println(" ".repeat(pad) + title);
        System.out.println("=".repeat(WIDTH));
    }

    public static void line() { System.out.println("-".repeat(WIDTH)); }
    public static void ok(String msg) { System.out.println("[OK] " + msg); }
    public static void error(String msg) { System.out.println("[X]  " + msg); }
    public static void info(String msg) { System.out.println("     " + msg); }

    public static String bookingLine(Booking b) {
        return String.format("#%-3d %-10s %s -> %s | %-8s | %s (%.1fh)",
                b.getId(), b.getStatus(), b.getLearnerName(), b.getTeacherName(),
                b.getSkillName(), DateUtil.format(b.getScheduledAt()), b.getDurationHours());
    }

    public static String teacherLine(int rank, Student s, String proficiency) {
        return String.format("%d. [ID %d] %-12s %-6s rating: %-14s %s",
                rank, s.getId(), s.getName(), s.getDepartment(), s.ratingText(), proficiency);
    }

    public static String reviewLine(Review r) {
        return String.format("Booking #%d | %s | by %s | %d/5 | %s",
                r.getBookingId(), r.getSkillName(), r.getReviewerName(), r.getRating(), r.getComment());
    }

    public static String messageLine(Message m) {
        String booking = m.getBookingId() == null ? "" : " (booking #" + m.getBookingId() + ")";
        return String.format("[%s] %s -> %s%s: %s",
                DateUtil.format(m.getSentAt()), m.getSenderName(), m.getReceiverName(), booking, m.getBody());
    }
}
