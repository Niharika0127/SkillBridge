package com.skillswap.main;

import com.skillswap.exception.SkillSwapException;
import com.skillswap.model.Admin;
import com.skillswap.model.Booking;
import com.skillswap.model.Skill;
import com.skillswap.model.User;
import com.skillswap.util.Display;

import java.sql.SQLException;
import java.nio.file.Paths;
import java.nio.file.Path;
import java.io.IOException;
import java.time.LocalDateTime;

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
            System.out.println(" 7. Existing reports");
            System.out.println(" 8. Analytics Dashboard");
            System.out.println(" 9. Export CSV Reports");
            System.out.println("10. Teacher Availability Management");
            System.out.println("11. Notification Centre");
            System.out.println("12. Import CSV Data");
            System.out.println("13. Database Backup (CSV)");
            System.out.println("14. Run Multithreading Demo");
            System.out.println("15. Run Producer-Consumer Demo");
            System.out.println("16. Database Operations");
            System.out.println("17. Logout");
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
                    case 8 -> System.out.println(ctx.analyticsService.dashboard());
                    case 9 -> exportCsv();
                    case 10 -> availabilityMenu();
                    case 11 -> notificationMenu();
                    case 12 -> importCsv();
                    case 13 -> backupCsv();
                    case 14 -> demos.runMultithreadingDemo();
                    case 15 -> demos.runProducerConsumerDemo();
                    case 16 -> databaseMenu.run();
                    case 17 -> { loggedIn = false; Display.ok("Logged out."); }
                    default -> Display.error("Invalid choice.");
                }
            } catch (SkillSwapException e) {
                Display.error(e.getMessage());
            } catch (SQLException e) {
                Display.error("Database error: " + e.getMessage());
            }
        }
    }

    private void exportCsv() throws SQLException {
        System.out.println("1 Students  2 Teachers  3 Skills  4 Bookings  5 Reviews  6 Statistics");
        String[] types={"students","teachers","skills","bookings","reviews","statistics"};
        int n=ctx.in.readInt("Report type: ",1,6);
        try { Path file=ctx.csvExportService.export(types[n-1]); Display.ok("CSV exported: "+file.toAbsolutePath()); }
        catch(IOException e){Display.error("File error: "+e.getMessage());}
    }
    private void backupCsv() throws SQLException {
        String[] types={"students","teachers","skills","bookings","reviews","statistics"};
        for(String type:types)try{System.out.println("Backup: "+ctx.csvExportService.export(type));}catch(IOException e){Display.error(e.getMessage());}
    }
    private void importCsv() {
        System.out.println("1 Import students CSV  2 Import skills CSV"); int n=ctx.in.readInt("Choice: ",1,2);
        String path=ctx.in.readLine("CSV file path: ");
        try {int count=n==1?ctx.csvImportService.importStudents(Paths.get(path)):ctx.csvImportService.importSkills(Paths.get(path));ctx.reloadAll();Display.ok(count+" records imported.");}
        catch(Exception e){Display.error("Import rejected: "+e.getMessage());}
    }
    private void availabilityMenu() throws SQLException {
        System.out.println("1 Add slot  2 View slots  3 Mark unavailable  4 Mark available  5 Remove slot");
        int n=ctx.in.readInt("Choice: ",1,5);
        if(n==1){int teacher=ctx.in.readInt("Teacher ID: ");LocalDateTime a=ctx.in.readDateTime("Start");LocalDateTime b=ctx.in.readDateTime("End");ctx.availabilityService.add(teacher,a,b);Display.ok("Availability added.");}
        else if(n==2){for(var slot:ctx.availabilityService.list(null))System.out.println(slot);}
        else if(n==3||n==4){int id=ctx.in.readInt("Slot ID: ");Display.ok(ctx.availabilityService.update(id,n==4)?"Availability updated.":"Slot updated.");}
        else {int id=ctx.in.readInt("Slot ID: ");Display.ok(ctx.availabilityService.remove(id)?"Slot removed.":"Slot not found.");}
    }
    private void notificationMenu() throws SQLException {
        int id=ctx.in.readInt("User ID to view notification history: ");
        var items=ctx.notificationService.history(id);if(items.isEmpty())Display.info("No notifications found.");else items.forEach(System.out::println);
        if(ctx.in.readYesNo("Mark a notification as read?")){int nid=ctx.in.readInt("Notification ID: ");ctx.notificationService.markRead(nid,id);Display.ok("Notification updated.");}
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
