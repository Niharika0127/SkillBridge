package com.skillswap.main;

import com.skillswap.exception.SkillSwapException;
import com.skillswap.model.Admin;
import com.skillswap.model.Student;
import com.skillswap.model.User;
import com.skillswap.util.Display;
import java.sql.SQLException;

/** Entry point: start-up checks and the pre-login menu. */
public class SkillSwapApp {

    public static void main(String[] args) {
        AppContext ctx = new AppContext();
        try {
            ctx.start();                                   // connects to MySQL, loads data, makes sure an admin exists
        } catch (SQLException e) {
            Display.error("Cannot use the database: " + e.getMessage());
            Display.info("1) Is MySQL running?  2) Did you run database/skillswap_schema.sql?");
            Display.info("3) Are the URL / user / password in src/main/resources/db.properties correct?");
            return;
        } catch (SkillSwapException e) {
            Display.error("Start-up problem: " + e.getMessage());
            return;
        }

        DemoRunner demos = new DemoRunner(ctx);
        DatabaseMenu databaseMenu = new DatabaseMenu(ctx);
        StudentMenu studentMenu = new StudentMenu(ctx, demos, databaseMenu);
        AdminMenu adminMenu = new AdminMenu(ctx, demos, databaseMenu);

        if (ctx.userService.getStudents().isEmpty()
                && ctx.in.readYesNo("The database has no students yet. Load the sample data now?")) {
            try {
                Display.ok(ctx.sampleDataLoader.load());
            } catch (SkillSwapException | SQLException e) {
                Display.error("Could not load sample data: " + e.getMessage());
            }
        }

        boolean running = true;
        while (running) {
            Display.banner("SKILL BRIDGE - STUDENT SKILL EXCHANGE");
            System.out.println("1. Register Student");
            System.out.println("2. Login");
            System.out.println("3. View Top-Rated Teachers");
            // System.out.println("4. Run Multithreading Demo");
            // System.out.println("5. Run Producer-Consumer Demo");
            // System.out.println("6. Database Operations");
            System.out.println("7. Exit");
            int choice = ctx.in.readInt("Enter your choice: ");
            switch (choice) {
                case 1 -> register(ctx);
                case 2 -> login(ctx, studentMenu, adminMenu);
                case 3 -> System.out.println(ctx.reportService.topTeachersReport(5));
                // case 4 -> demos.runMultithreadingDemo();
                // case 5 -> demos.runProducerConsumerDemo();
                // case 6 -> databaseMenu.run();
                case 7 -> { running = false; System.out.println("Thank you for using Skill Bridge. Goodbye!"); }
                default -> Display.error("Invalid choice. Enter a number from 1 to 7.");
            }
        }
    }

    private static void register(AppContext ctx) {
        Display.banner("REGISTER STUDENT");
        String name = ctx.in.readLine("Full name: ");
        String email = ctx.in.readLine("Email: ");
        String password = ctx.in.readLine("Password (min 6 characters): ");
        String department = ctx.in.readLine("Department (e.g. CSE): ");
        String bio = ctx.in.readLine("Short bio (optional): ");
        try {
            Student s = ctx.userService.registerStudent(name, email, password, department, bio);
            Display.ok("Registered successfully!");
            System.out.println("  " + s.describe());
        } catch (SkillSwapException e) {                   // InvalidUserException / DuplicateRecordException
            Display.error("Registration failed: " + e.getMessage());
        } catch (SQLException e) {
            Display.error("Database error: " + e.getMessage());
        }
    }

    private static void login(AppContext ctx, StudentMenu studentMenu, AdminMenu adminMenu) {
        Display.banner("LOGIN");
        String email = ctx.in.readLine("Email: ");
        String password = ctx.in.readLine("Password: ");
        try {
            User user = ctx.userService.authenticate(email, password);
            Display.ok("Welcome, " + user.getName() + "!");
            if (user instanceof Admin) {
                adminMenu.run((Admin) user);
            } else {
                studentMenu.run((Student) user);
            }
        } catch (SkillSwapException e) {
            Display.error(e.getMessage());
        }
    }
}
