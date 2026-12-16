package com.skillswap.service;

import com.skillswap.database.DBConnection;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Exports live MySQL tables to Excel-compatible UTF-8 CSV files. */
public class CsvExportService {
    private final Path root = Paths.get("reports");

    public Path export(String key) throws SQLException, IOException {
        String sql = switch (key.toLowerCase()) {
            case "students" -> "SELECT user_id,name,email,department,bio,created_at FROM users WHERE role='STUDENT'";
            case "teachers" ->
                "SELECT DISTINCT u.user_id,u.name,u.email,u.department FROM users u JOIN user_skills us ON u.user_id=us.user_id WHERE us.skill_type='TEACH'";
            case "skills" -> "SELECT skill_id,skill_name,category FROM skills";
            case "bookings" ->
                "SELECT booking_id,teacher_id,learner_id,skill_id,scheduled_at,duration_hours,status FROM bookings";
            case "reviews" -> "SELECT review_id,booking_id,reviewer_id,rating,comment_text,created_at FROM reviews";
            case "statistics" -> "SELECT status,COUNT(*) AS total FROM bookings GROUP BY status";
            default -> throw new IllegalArgumentException("Unknown report type");
        };
        Files.createDirectories(root);
        Path file = root.resolve(key.toLowerCase() + "_"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".csv");
        try (Connection c = DBConnection.getConnection();
                Statement st = c.createStatement();
                ResultSet rs = st.executeQuery(sql);
                BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            ResultSetMetaData md = rs.getMetaData();
            for (int i = 1; i <= md.getColumnCount(); i++) {
                if (i > 1)
                    w.write(',');
                w.write(csv(md.getColumnLabel(i)));
            }
            w.newLine();
            while (rs.next()) {
                for (int i = 1; i <= md.getColumnCount(); i++) {
                    if (i > 1)
                        w.write(',');
                    w.write(csv(rs.getString(i)));
                }
                w.newLine();
            }
        }
        return file;
    }

    private String csv(String s) {
        if (s == null)
            return "";
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
