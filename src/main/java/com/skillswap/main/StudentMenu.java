package com.skillswap.main;

import com.skillswap.exception.SkillSwapException;
import com.skillswap.exception.SlotUnavailableException;
import com.skillswap.model.Booking;
import com.skillswap.model.BookingStatus;
import com.skillswap.model.Message;
import com.skillswap.model.Proficiency;
import com.skillswap.model.Review;
import com.skillswap.model.Skill;
import com.skillswap.model.SkillType;
import com.skillswap.model.Student;
import com.skillswap.model.User;
import com.skillswap.model.UserSkill;
import com.skillswap.util.Display;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Menu shown after a STUDENT logs in. Each option is a small method that calls
 * the service layer.
 */
class StudentMenu {
    private final AppContext ctx;
    private final DemoRunner demos;
    private final DatabaseMenu databaseMenu;
    private Student me;
    private boolean loggedIn;

    StudentMenu(AppContext ctx, DemoRunner demos, DatabaseMenu databaseMenu) {
        this.ctx = ctx;
        this.demos = demos;
        this.databaseMenu = databaseMenu;
    }

    void run(Student student) {
        this.me = student;
        this.loggedIn = true;
        while (loggedIn) {
            printMenu();
            int choice = ctx.in.readInt("Enter your choice: ");
            try {
                switch (choice) {
                    case 1 -> manageProfile();
                    case 2 -> skillCatalogue();
                    case 3 -> declareSkill();
                    case 4 -> viewMySkills();
                    case 5 -> searchTeachers();
                    case 6 -> sendBookingRequest();
                    case 7 -> viewMyBookings();
                    case 8 -> respondToBooking();
                    case 9 -> manageReviews();
                    case 10 -> manageMessages();
                    case 11 -> viewStudents();
                    case 12 -> topTeachers();
                    case 13 -> demos.runMultithreadingDemo();
                    case 14 -> demos.runProducerConsumerDemo();
                    case 15 -> databaseMenu.run();
                    case 17 -> shareOnlineSession();
                    case 18 -> viewOnlineSessionLink();
                    case 19 -> viewNotifications();
                    case 16 -> {
                        loggedIn = false;
                        Display.ok("Logged out.");
                    }
                    default -> Display.error("Invalid choice. Enter a number from 1 to 19.");
                }
            } catch (SkillSwapException e) {
                Display.error(e.getMessage());
            } catch (SQLException e) {
                Display.error("Database error: " + e.getMessage());
            }
        }
    }

    private void printMenu() {
        Display.banner("STUDENT MENU - " + me.getName() + " (" + me.getDepartment() + ")");
        System.out.println(" 1. Manage My Profile");
        System.out.println(" 2. Skill Catalogue (view / search / add)");
        System.out.println(" 3. Declare Skills (Teach/Learn)");
        System.out.println(" 4. View My Skills");
        System.out.println(" 5. Search Teachers");
        System.out.println(" 6. Send Booking Request");
        System.out.println(" 7. View My Bookings");
        System.out.println(" 8. Accept / Decline / Complete / Cancel Booking");
        System.out.println(" 9. Manage Reviews");
        System.out.println("10. Messages");
        System.out.println("11. View Students (all / by department / by ID)");
        System.out.println("12. View Top-Rated Teachers");
        // System.out.println("13. Run Multithreading Demo");
        // System.out.println("14. Run Producer-Consumer Demo");
        // System.out.println("15. Database Operations");
        System.out.println("17. Share Google Meet Link");
        System.out.println("18. View Online Session Link");
        System.out.println("19. View Notifications");
        System.out.println("16. Logout");
    }

    // ---------- profile ----------

    private void manageProfile() throws SkillSwapException, SQLException {
        Display.banner("MY PROFILE");
        System.out.println(me.describe());
        System.out.println("Bio: " + (me.getBio().isEmpty() ? "-" : me.getBio()));
        System.out.println("1. Update name / department / bio");
        System.out.println("2. Change email");
        System.out.println("3. Delete my account");
        System.out.println("0. Back");
        int c = ctx.in.readInt("Enter your choice: ", 0, 3);
        if (c == 1) {
            String name = ctx.in.readLine("Name [" + me.getName() + "] (Enter keeps current): ");
            String dept = ctx.in.readLine("Department [" + me.getDepartment() + "]: ");
            String bio = ctx.in.readLine("Bio (Enter keeps current): ");
            ctx.userService.updateProfile(me.getId(), name.isEmpty() ? me.getName() : name,
                    dept.isEmpty() ? me.getDepartment() : dept, bio.isEmpty() ? me.getBio() : bio);
            Display.ok("Profile updated.");
        } else if (c == 2) {
            ctx.userService.updateEmail(me.getId(), ctx.in.readLine("New email: "));
            Display.ok("Email updated to " + me.getEmail());
        } else if (c == 3 && ctx.in.readYesNo("Really delete your account?")) {
            ctx.userService.deleteUser(me.getId());
            ctx.skillService.loadFromDatabase();
            Display.ok("Account deleted.");
            loggedIn = false;
        }
    }

    // ---------- skills ----------

    private void skillCatalogue() throws SkillSwapException, SQLException {
        System.out.println("1. View all skills   2. Search skill by name   3. Add a new skill   0. Back");
        int c = ctx.in.readInt("Enter your choice: ", 0, 3);
        if (c == 1) {
            for (Skill s : ctx.skillService.getAllSkills())
                System.out.println(s);
        } else if (c == 2) {
            String name = ctx.in.readLine("Skill name: ");
            Skill s = ctx.skillService.findByName(name);
            System.out.println(s == null ? "[X]  Skill not found: " + name : s.toString());
        } else if (c == 3) {
            String name = ctx.in.readLine("New skill name: ");
            String category = ctx.in.readLine("Category [General]: ");
            Display.ok("Skill added: " + ctx.skillService.addSkill(name, category));
        }
    }

    private void declareSkill() throws SkillSwapException, SQLException {
        for (Skill s : ctx.skillService.getAllSkills())
            System.out.println("  " + s);
        String name = ctx.in.readLine("Skill name: ");
        Skill skill = ctx.skillService.findByName(name);
        if (skill == null) {
            Display.error("Skill not found. Add it first from 'Skill Catalogue'.");
            return;
        }
        int type = ctx.in.readInt("1 = TEACH, 2 = LEARN: ", 1, 2);
        Proficiency level = null;
        if (type == 1) {
            System.out.println("Proficiency: 1 BEGINNER, 2 INTERMEDIATE, 3 ADVANCED, 4 EXPERT");
            level = Proficiency.values()[ctx.in.readInt("Your level: ", 1, 4) - 1];
        }
        UserSkill us = ctx.skillService.declareSkill(me.getId(), skill, type == 1 ? SkillType.TEACH : SkillType.LEARN,
                level);
        Display.ok("Declared: " + us);
    }

    private void viewMySkills() {
        List<UserSkill> list = ctx.skillService.getUserSkills(me.getId());
        if (list.isEmpty()) {
            Display.info("You have not declared any skills yet.");
        }
        for (UserSkill us : list)
            System.out.println("  " + us);
    }

    // ---------- matching & bookings ----------

    private void searchTeachers() {
        String name = ctx.in.readLine("Skill to learn: ");
        Skill skill = ctx.skillService.findByName(name);
        if (skill == null) {
            Display.error("Skill not found: " + name);
            return;
        }
        showTeachers(skill);
    }

    private int showTeachers(Skill skill) {
        List<Student> teachers = ctx.matchingService.findTeachers(skill);
        System.out.println("Teachers for " + skill.getName() + " (best rated first):");
        int rank = 1;
        for (Student t : teachers) {
            System.out.println("  " + Display.teacherLine(rank++, t, ctx.matchingService.proficiencyText(t, skill)));
        }
        if (teachers.isEmpty()) {
            Display.info("Nobody teaches " + skill.getName() + " yet.");
        }
        return teachers.size();
    }

    private void sendBookingRequest() {
        String name = ctx.in.readLine("Skill you want to learn: ");
        Skill skill = ctx.skillService.findByName(name);
        if (skill == null) {
            Display.error("Skill not found: " + name);
            return;
        }
        if (showTeachers(skill) == 0) {
            return;
        }
        int teacherId = ctx.in.readInt("Teacher ID: ");
        LocalDateTime slot = ctx.in.readDateTime("Date and time");
        double hours = ctx.in.readDouble("Duration in hours [1.0]: ", 1.0);
        try {
            Booking b = ctx.bookingService.createBooking(me.getId(), teacherId, skill.getId(), slot, hours);
            System.out.println("DEBUG: Booking created: " + b.getId());
System.out.println("DEBUG: Sending notification to teacher ID: " + teacherId);

ctx.notificationService.send(
        teacherId,
        "NEW_BOOKING",
        me.getName() + " sent you a new booking request for "
                + skill.getName() + ". Booking #" + b.getId()
);

System.out.println("DEBUG: Notification sent successfully!");
            // Notify teacher about the new booking request
            ctx.notificationService.send(
                    teacherId,
                    "NEW_BOOKING",
                    me.getName() + " sent you a new booking request for "
                            + skill.getName() + ". Booking #" + b.getId());
            Display.line();
            System.out.println("Booking ID : #" + b.getId());
            System.out.println("Teacher    : " + b.getTeacherName() + "   Learner: " + b.getLearnerName());
            System.out.println("Skill      : " + b.getSkillName());
            System.out.println("Slot       : " + Display.bookingLine(b).split("\\| ")[2]);
            System.out.println("Status     : " + b.getStatus());
            Display.ok("Request submitted. The teacher can now accept or decline it.");
        } catch (SlotUnavailableException e) {
            Display.error("REJECTED: " + e.getMessage());
        } catch (SkillSwapException e) {
            Display.error("REJECTED: " + e.getMessage());
        } catch (SQLException e) {
            Display.error("Database error: " + e.getMessage());
        }
    }

    private void viewMyBookings() throws SQLException {

        // Refresh latest bookings from shared MySQL database
        ctx.bookingService.refreshBookings();

        List<Booking> mine = ctx.bookingService.getForUser(me.getId());

        if (mine.isEmpty()) {
            Display.info("You have no bookings yet.");
        }

        for (Booking b : mine) {
            String role = b.getTeacherId() == me.getId()
                    ? "[teaching]"
                    : "[learning]";

            System.out.println(role + " " + Display.bookingLine(b));
        }
    }

    // ---------- online sessions ----------

    private void shareOnlineSession() throws SQLException, SkillSwapException {

        // Refresh latest bookings
        ctx.bookingService.refreshBookings();
        List<Booking> bookings = ctx.bookingService.getForUser(me.getId());
        System.out.println("\nCONFIRMED BOOKINGS (as teacher):");
        boolean found = false;

        for (Booking b : bookings) {
            if (b.getTeacherId() == me.getId() && b.getStatus() == BookingStatus.CONFIRMED) {
                System.out.println(Display.bookingLine(b));
                found = true;
            }
        }
        if (!found) {
            Display.info("You have no confirmed bookings as a teacher.");
            return;
        }

        int bookingId = ctx.in.readInt("Enter Booking ID: ");
        String link = ctx.in.readLine("Paste Google Meet link: ");
        Booking booking = ctx.bookingService.shareMeetingLink(me.getId(), bookingId, link);

        // Notify the learner after the link has been successfully saved.
        ctx.notificationService.send(booking.getLearnerId(), "ONLINE_SESSION",
                "Your teacher has shared a Google Meet link for Booking #" + bookingId + ": " + link.trim());
        Display.ok("Meeting link saved and learner notified.");
    }

    private void viewOnlineSessionLink() throws SQLException {
        ctx.bookingService.refreshBookings();
        List<Booking> bookings = ctx.bookingService.getForUser(me.getId());
        boolean found = false;
        System.out.println("\nYOUR ONLINE SESSION LINKS:");

        for (Booking b : bookings) {
            if (b.getStatus() == BookingStatus.CONFIRMED
                    && b.getMeetingLink() != null && !b.getMeetingLink().isBlank()) {
                System.out.println("--------------------------------");
                System.out.println("Booking ID: #" + b.getId());
                System.out.println("Meeting Link: " + b.getMeetingLink());
                found = true;
            }
        }
        if (!found)
            Display.info("No meeting links available yet.");
    }

private void viewNotifications() throws SQLException {

    List<String> notifications =
            ctx.notificationService.history(me.getId());

    if (notifications.isEmpty()) {
        Display.info("You have no notifications.");
        return;
    }

    System.out.println("\nYOUR NOTIFICATIONS:");

    for (String notification : notifications) {
        System.out.println(notification);
    }
}

    private void respondToBooking() throws SkillSwapException, SQLException {
        ctx.bookingService.refreshBookings();
        boolean any = false;
        for (Booking b : ctx.bookingService.getForUser(me.getId())) {
            if (b.isActive()) {
                String role = b.getTeacherId() == me.getId() ? "[teaching]" : "[learning]";
                System.out.println(role + " " + Display.bookingLine(b));
                any = true;
            }
        }
        if (!any) {
            Display.info("No active bookings (REQUESTED or CONFIRMED).");
            return;
        }
        int id = ctx.in.readInt("Booking ID: ");
        System.out
                .println("1. Accept (teacher)  2. Decline (teacher)  3. Mark completed (teacher)  4. Cancel  0. Back");
        int c = ctx.in.readInt("Action: ", 0, 4);
        if (c == 0) {
            return;
        }
        BookingStatus target = new BookingStatus[] { BookingStatus.CONFIRMED, BookingStatus.DECLINED,
                BookingStatus.COMPLETED, BookingStatus.CANCELLED }[c - 1];
        Booking b = ctx.bookingService.changeStatus(me.getId(), id, target, false);
        Display.ok("Booking #" + b.getId() + " is now " + b.getStatus() + ". The other person was notified.");
        for (Booking declined : ctx.bookingService.getLastAutoDeclined()) {
            Display.info("Clashing request #" + declined.getId() + " from " + declined.getLearnerName()
                    + " was DECLINED automatically (teacher already booked for this slot).");
        }
    }

    // ---------- reviews ----------

    private void manageReviews() throws SkillSwapException, SQLException {
        System.out.println("1. Review a completed session   2. Reviews about me   3. Reviews I wrote   0. Back");
        int c = ctx.in.readInt("Enter your choice: ", 0, 3);
        if (c == 1) {
            List<Booking> reviewable = ctx.reviewService.getReviewableBookings(me.getId());
            if (reviewable.isEmpty()) {
                Display.info("You have no completed sessions waiting for a review.");
                return;
            }
            for (Booking b : reviewable)
                System.out.println("  " + Display.bookingLine(b));
            int bookingId = ctx.in.readInt("Booking ID to review: ");
            Integer rating = ctx.in.readInt("Rating (1-5): "); // autoboxed to Integer
            String comment = ctx.in.readLine("Comment: ");
            ctx.reviewService.submitReview(me.getId(), bookingId, rating, comment);
            Display.ok("Review saved. The teacher's average rating has been updated.");
        } else if (c == 2) {
            printReviews(ctx.reviewService.getReviewsAboutTeacher(me.getId()));
        } else if (c == 3) {
            printReviews(ctx.reviewService.getReviewsWrittenBy(me.getId()));
        }
    }

    private void printReviews(List<Review> reviews) {
        if (reviews.isEmpty()) {
            Display.info("No reviews yet.");
        }
        for (Review r : reviews)
            System.out.println("  " + Display.reviewLine(r));
    }

    // ---------- messages ----------

    private void manageMessages() throws SkillSwapException, SQLException {
        System.out.println("1. View all my messages   2. Send a message   3. Conversation with one user   0. Back");
        int c = ctx.in.readInt("Enter your choice: ", 0, 3);
        if (c == 1) {
            printMessages(ctx.messageService.getMessagesForUser(me.getId()));
        } else if (c == 2) {
            int receiver = ctx.in.readInt("Receiver user ID: ");
            String bookingText = ctx.in.readLine("Booking ID (Enter to skip): ");
            Integer bookingId = null;
            if (!bookingText.isEmpty()) {
                try {
                    bookingId = Integer.valueOf(bookingText);
                } catch (NumberFormatException e) {
                    Display.error("Booking ID must be a number.");
                    return;
                }
            }
            String body = ctx.in.readLine("Message: ");
            ctx.messageService.send(me.getId(), receiver, bookingId, body);
            Display.ok("Message sent.");
        } else if (c == 3) {
            int other = ctx.in.readInt("Other user's ID: ");
            ctx.userService.getById(other);
            printMessages(ctx.messageService.getConversation(me.getId(), other));
        }
    }

    private void printMessages(List<Message> messages) {
        if (messages.isEmpty()) {
            Display.info("No messages.");
        }
        for (Message m : messages)
            System.out.println("  " + Display.messageLine(m));
    }

    // ---------- students & rankings ----------

    private void viewStudents() {
        System.out.println("1. All students   2. Filter by department   3. Search by ID   0. Back");
        int c = ctx.in.readInt("Enter your choice: ", 0, 3);
        if (c == 1) {
            for (Student s : ctx.userService.getStudents())
                System.out.println("  " + s.describe());
        } else if (c == 2) {
            String dept = ctx.in.readLine("Department (e.g. CSE): ");
            List<Student> list = ctx.userService.filterStudentsByDepartment(dept);
            if (list.isEmpty())
                Display.info("No students found in " + dept + ".");
            for (Student s : list)
                System.out.println("  " + s.describe());
        } else if (c == 3) {
            int id = ctx.in.readInt("Student ID: ");
            User u = ctx.userService.findById(id);
            System.out.println(u == null ? "[X]  No user found with ID " + id + "." : "  " + u.describe());
        }
    }

    private void topTeachers() {
        System.out.println(ctx.reportService.topTeachersReport(5));
    }
}
