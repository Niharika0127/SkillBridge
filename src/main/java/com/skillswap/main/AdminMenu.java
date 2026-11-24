package com.skillswap.main;

import com.skillswap.exception.SkillSwapException;
import com.skillswap.model.Admin;
import com.skillswap.model.Booking;
import com.skillswap.model.Skill;
import com.skillswap.model.User;
import com.skillswap.util.Display;

import java.sql.SQLException;

/** Menu shown after an ADMIN logs in. */
class AdminMenu {
    private final AppContext ctx;
    private final DemoRunner demos;
    private final DatabaseMenu databaseMenu;

    AdminMenu(AppContext ctx, DemoRunner demos, DatabaseMenu databaseMenu) {
        this.ctx = ctx;
        this.demos = demos;
        this.databaseMenu = databaseMenu;
    }

    void run(Admin admin) {
        boolean loggedIn = true;
        while (loggedIn) {
            Display.banner("ADMIN MENU - " + admin.getName());
            System.out.println(" 1. View all users");
            System.out.println(" 2. Search user by ID");
            System.out.println(" 3. Delete user");
            System.out.println(" 4. Add skill to catalogue");
            System.out.println(" 5. View skill catalogue / search skill");
            System.out.println(" 6. View all bookings");
            System.out.println(" 7. Reports (bookings, departments, top teachers)");
            System.out.println(" 8. View top-rated teachers");
            System.out.println(" 9. Run Multithreading Demo");
            System.out.println("10. Run Producer-Consumer Demo");
            System.out.println("11. Database Operations");
            System.out.println("12. Logout");
            int choice = ctx.in.readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> { for (User u : ctx.userService.getAllUsers()) System.out.println(u.describe()); }
                    case 2 -> searchUser();
                    case 3 -> deleteUser();
                    case 4 -> addSkill();
                    case 5 -> viewSkills();
                    case 6 -> viewBookings();
                    case 7 -> {
                        System.out.println(ctx.reportService.bookingStatusReport());
                        System.out.println(ctx.reportService.studentsByDepartmentReport());
                        System.out.println(ctx.reportService.topTeachersReport(5));
                    }
                    case 8 -> System.out.println(ctx.reportService.topTeachersReport(5));
                    case 9 -> demos.runMultithreadingDemo();
                    case 10 -> demos.runProducerConsumerDemo();
                    case 11 -> databaseMenu.run();
                    case 12 -> { loggedIn = false; Display.ok("Logged out."); }
                    default -> Display.error("Invalid choice.");
                }
            } catch (SkillSwapException e) {
                Display.error(e.getMessage());
            } catch (SQLException e) {
                Display.error("Database error: " + e.getMessage());
            }
        }
    }

    private void searchUser() {
        int id = ctx.in.readInt("User ID: ");
        User u = ctx.userService.findById(id);
        if (u == null) {
            Display.error("No user found with ID " + id + ".");
        } else {
            System.out.println(u.describe());
        }
    }

    private void deleteUser() throws SkillSwapException, SQLException {
        int id = ctx.in.readInt("ID of the user to delete: ");
        User u = ctx.userService.getById(id);
        if (u instanceof Admin) {
            Display.error("Admin accounts cannot be deleted here.");
            return;
        }
        if (ctx.in.readYesNo("Delete " + u.getName() + "?")) {
            ctx.userService.deleteUser(id);
            ctx.skillService.loadFromDatabase();               // their skill links were removed by ON DELETE CASCADE
            Display.ok("User deleted.");
        }
    }

    private void addSkill() throws SkillSwapException, SQLException {
        String name = ctx.in.readLine("Skill name: ");
        String category = ctx.in.readLine("Category (e.g. Programming, Design) [General]: ");
        Skill s = ctx.skillService.addSkill(name, category);
        Display.ok("Skill added: " + s);
    }

    private void viewSkills() {
        String name = ctx.in.readLine("Skill name to search (Enter = list all): ");
        if (name.isEmpty()) {
            for (Skill s : ctx.skillService.getAllSkills()) System.out.println(s);
            return;
        }
        Skill s = ctx.skillService.findByName(name);
        System.out.println(s == null ? "[X]  Skill not found: " + name : s.toString());
    }

    private void viewBookings() {
        if (ctx.bookingService.getAll().isEmpty()) {
            Display.info("No bookings yet.");
        }
        for (Booking b : ctx.bookingService.getAll()) {
            System.out.println(Display.bookingLine(b));
        }
    }
}
