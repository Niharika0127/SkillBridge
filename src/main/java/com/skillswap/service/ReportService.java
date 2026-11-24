package com.skillswap.service;

import com.skillswap.model.Booking;
import com.skillswap.model.BookingStatus;
import com.skillswap.model.Student;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Builds formatted text reports with StringBuilder (no streams - those belong to a later milestone). */
public class ReportService {
    private final UserService userService;
    private final BookingService bookingService;
    private final MatchingService matchingService;

    public ReportService(UserService userService, BookingService bookingService, MatchingService matchingService) {
        this.userService = userService;
        this.bookingService = bookingService;
        this.matchingService = matchingService;
    }

    public String bookingStatusReport() {
        Map<BookingStatus, Integer> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus s : BookingStatus.values()) {
            counts.put(s, 0);
        }
        List<Booking> all = bookingService.getAll();
        for (Booking b : all) {
            counts.put(b.getStatus(), counts.get(b.getStatus()) + 1);     // unboxing + boxing
        }
        StringBuilder sb = new StringBuilder();
        sb.append("BOOKINGS BY STATUS\n").append("------------------\n");
        for (Map.Entry<BookingStatus, Integer> e : counts.entrySet()) {
            sb.append(String.format("%-10s : %d%n", e.getKey(), e.getValue()));
        }
        sb.append(String.format("%-10s : %d%n", "TOTAL", all.size()));
        return sb.toString();
    }

    public String studentsByDepartmentReport() {
        Map<String, Integer> counts = new TreeMap<>();
        for (Student s : userService.getStudents()) {
            Integer current = counts.get(s.getDepartment());
            counts.put(s.getDepartment(), current == null ? 1 : current + 1);
        }
        StringBuilder sb = new StringBuilder();
        sb.append("STUDENTS BY DEPARTMENT\n").append("----------------------\n");
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            sb.append(String.format("%-10s : %d%n", e.getKey(), e.getValue()));
        }
        return sb.toString();
    }

    public String topTeachersReport(int limit) {
        StringBuilder sb = new StringBuilder();
        sb.append("TOP-RATED TEACHERS\n").append("------------------\n");
        int rank = 1;
        for (Student s : matchingService.topRatedTeachers(limit)) {
            sb.append(String.format("%d. %-12s %-6s %s%n", rank++, s.getName(), s.getDepartment(), s.ratingText()));
        }
        if (rank == 1) {
            sb.append("(no teachers yet)\n");
        }
        return sb.toString();
    }
}
