package com.skillswap.main;

import com.skillswap.database.DBConnection;
import com.skillswap.exception.SkillSwapException;
import com.skillswap.model.Booking;
import com.skillswap.model.BookingStatus;
import com.skillswap.model.User;
import com.skillswap.util.Display;

import java.sql.SQLException;

/** Milestone 5 tools: connection test, sample data, persistence check, transactions, PreparedStatement demo. */
class DatabaseMenu {
    private static final String[] TABLES = {"users", "skills", "user_skills", "bookings", "reviews", "messages"};
    private final AppContext ctx;

    DatabaseMenu(AppContext ctx) {
        this.ctx = ctx;
    }

    void run() {
        boolean back = false;
        while (!back) {
            Display.banner("DATABASE OPERATIONS");
            System.out.println("1. Test connection and show table row counts");
            System.out.println("2. Load sample data (Asha, Rohan, Meera, Dev, Priya)");
            System.out.println("3. Reload everything from MySQL (persistence check)");
            System.out.println("4. Transaction demo - COMMIT (confirm a booking + notification)");
            System.out.println("5. Transaction demo - ROLLBACK (forced failure)");
            System.out.println("6. PreparedStatement demo (search user by email in MySQL)");
            System.out.println("0. Back");
            int choice = ctx.in.readInt("Enter your choice: ", 0, 6);
            try {
                switch (choice) {
                    case 1 -> showCounts();
                    case 2 -> Display.ok(ctx.sampleDataLoader.load());
                    case 3 -> reload();
                    case 4 -> transactionDemo(false);
                    case 5 -> transactionDemo(true);
                    case 6 -> preparedStatementDemo();
                    default -> back = true;
                }
            } catch (SkillSwapException e) {
                Display.error(e.getMessage());
            } catch (SQLException e) {
                Display.error("Database error: " + e.getMessage());
            }
        }
    }

    private void showCounts() throws SQLException {
        Display.ok("Connected to MySQL.");
        for (String table : TABLES) {
            System.out.printf("   %-12s %d rows%n", table, DBConnection.countRows(table));
        }
    }

    private void reload() throws SQLException {
        ctx.reloadAll();
        Display.ok("Reloaded from MySQL: " + ctx.userService.getAllUsers().size() + " users, "
                + ctx.skillService.getAllSkills().size() + " skills, "
                + ctx.bookingService.getAll().size() + " bookings.");
    }

    /**
     * Confirming a booking = UPDATE bookings + INSERT messages. Both run in one transaction.
     * COMMIT run: both changes become permanent.   ROLLBACK run: step 2 never happens, step 1 is undone.
     */
    private void transactionDemo(boolean forceFailure) throws SkillSwapException, SQLException {
        System.out.println("REQUESTED bookings available for the demo:");
        int shown = 0;
        for (Booking b : ctx.bookingService.getAll()) {
            if (b.getStatus() == BookingStatus.REQUESTED) {
                System.out.println("  " + Display.bookingLine(b));
                shown++;
            }
        }
        if (shown == 0) {
            Display.info("No REQUESTED booking exists. Send a booking request (or run the Producer-Consumer demo) first.");
            return;
        }
        int id = ctx.in.readInt("Booking ID: ");
        Booking b = ctx.bookingService.findById(id);
        if (b == null || b.getStatus() != BookingStatus.REQUESTED) {
            Display.error("Booking #" + id + " is not a REQUESTED booking.");
            return;
        }
        int notesBefore = ctx.messageDAO.countForBooking(id);
        System.out.println("Before: status=" + b.getStatus() + ", notification messages=" + notesBefore);
        try {
            ctx.bookingService.changeStatus(b.getTeacherId(), id, BookingStatus.CONFIRMED, forceFailure);
            Display.ok("Transaction COMMITTED.");
        } catch (SQLException e) {
            Display.error("Step failed: " + e.getMessage());
            Display.ok("Transaction ROLLED BACK.");
        }
        Booking fromDb = ctx.bookingDAO.findById(id);         // read straight from MySQL
        System.out.println("After (read from MySQL): status=" + fromDb.getStatus()
                + ", notification messages=" + ctx.messageDAO.countForBooking(id));
        if (forceFailure) {
            Display.info("Status is unchanged and no message was added: the partial update was undone.");
        }
    }

    private void preparedStatementDemo() throws SQLException {
        System.out.println("Try a normal email, or an injection attempt such as:  x' OR '1'='1");
        String email = ctx.in.readLine("Email to search in MySQL: ");
        User u = ctx.userService.findByEmailInDatabase(email);
        if (u == null) {
            Display.ok("No user found. The text was bound as a parameter (data), not executed as SQL.");
        } else {
            Display.ok("Found: " + u.describe());
        }
    }
}
