package com.skillswap.main;
// Plain-Java test program (no JUnit needed). Uses in-memory stand-ins for the MySQL DAOs so the
// business rules of the REAL service classes can be checked without a database.
// Run: see README section "Running the built-in tests".

import com.skillswap.dao.*;
import com.skillswap.exception.*;
import com.skillswap.model.*;
import com.skillswap.service.*;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.*;

public class ServiceRulesTest {
    // ---------- in-memory fake DAOs (override the MySQL ones) ----------
    static List<Booking> dbBookings = new ArrayList<>();
    static List<Review> dbReviews = new ArrayList<>();
    static int seq = 100;
    static UserDAO userDao;

    static class FUserDAO extends UserDAO {
        List<User> rows = new ArrayList<>();
        public int insert(User u) throws SQLException {
            for (User r : rows) if (r.getEmail().equals(u.getEmail())) throw new SQLIntegrityConstraintViolationException("dup");
            int id = rows.size() + 1; rows.add(u); return id; }
        public List<User> findAll() { return new ArrayList<>(rows); }
        public User findById(int id) { for (User u : rows) if (u.getId()==id) {
            if (u instanceof Student) { double sum=0; int n=0;
                for (Review r : dbReviews) for (Booking b : dbBookings) if (b.getId()==r.getBookingId() && b.getTeacherId()==id) { sum+=r.getRating(); n++; }
                ((Student)u).setAverageRating(n==0?0:sum/n); ((Student)u).setReviewCount(n);} return u; } return null; }
        public boolean update(int id, String n, String d, String b) { return true; }
        public boolean updateEmail(int id, String e) { return true; }
        public boolean delete(int id) throws SQLException { for (Booking b : dbBookings) if (b.getTeacherId()==id||b.getLearnerId()==id) throw new SQLIntegrityConstraintViolationException("fk");
            rows.removeIf(u -> u.getId()==id); return true; }
    }
    static class FSkillDAO extends SkillDAO {
        List<Skill> skills = new ArrayList<>(); List<UserSkill> us = new ArrayList<>();
        public int insertSkill(Skill s) { skills.add(s); return skills.size(); }
        public List<Skill> findAllSkills() { return new ArrayList<>(skills); }
        public int insertUserSkill(UserSkill u) { us.add(u); return us.size(); }
        public List<UserSkill> findAllUserSkills() { return new ArrayList<>(us); }
    }
    static class FBookingDAO extends BookingDAO {
        public int insert(Booking b) { dbBookings.add(b); return ++seq; }
        public List<Booking> findAll() { return new ArrayList<>(dbBookings); }
        public Booking findById(int id) { for (Booking b : dbBookings) if (b.getId()==id) return b; return null; }
        public void updateStatusWithNotification(int id, BookingStatus s, Message n, boolean fail) throws SQLException {
            if (fail) throw new SQLException("Simulated failure");
            // the real DAO would persist; in the fake the in-memory object IS the row, service sets it afterwards
        }
    }
    static class FReviewDAO extends ReviewDAO {
        public int insert(Review r) { dbReviews.add(r); return dbReviews.size(); }
        public boolean existsForBooking(int id) { for (Review r : dbReviews) if (r.getBookingId()==id) return true; return false; }
    }

    static int pass = 0, fail = 0;
    static void check(String name, boolean ok) { if (ok) pass++; else fail++; System.out.println((ok ? "PASS  " : "FAIL  ") + name); }
    interface Act { void run() throws Exception; }
    static String expect(Class<? extends Exception> type, Act a) {
        try { a.run(); return null; } catch (Exception e) { return type.isInstance(e) ? e.getMessage() : "WRONG:" + e; } }

    public static void main(String[] args) throws Exception {
        FUserDAO ud = new FUserDAO(); userDao = ud; FSkillDAO sd = new FSkillDAO(); FBookingDAO bd = new FBookingDAO(); FReviewDAO rd = new FReviewDAO();
        com.skillswap.concurrency.SlotManager sm = new com.skillswap.concurrency.SlotManager();
        UserService us = new UserService(ud); SkillService ss = new SkillService(sd);
        MatchingService ms = new MatchingService(us, ss); BookingService bs = new BookingService(bd, us, ss, sm);
        ReviewService rs = new ReviewService(rd, bs, us);

        System.out.println("== M1 validation ==");
        Student asha = us.registerStudent("Asha", "Asha@College.edu ", "pass123", "cse", "");
        check("valid registration normalises email+dept", asha.getEmail().equals("asha@college.edu") && asha.getDepartment().equals("CSE"));
        System.out.println("   blank name  -> " + expect(InvalidUserException.class, () -> us.registerStudent("   ", "x@y.com", "pass123", "CSE", "")));
        System.out.println("   bad email   -> " + expect(InvalidUserException.class, () -> us.registerStudent("Bob", "bob@@college", "pass123", "CSE", "")));
        check("blank name rejected", expect(InvalidUserException.class, () -> us.registerStudent("", "x@y.com", "pass123", "CSE", "")) != null);
        check("email without dot in domain rejected", expect(InvalidUserException.class, () -> us.registerStudent("Bob", "bob@college", "pass123", "CSE", "")) != null);
        check("apostrophe name accepted", us.registerStudent("D'Souza", "ds@college.edu", "pass123", "IT", "") != null);
        check("short password rejected", expect(InvalidUserException.class, () -> us.registerStudent("Bob", "b@c.com", "123", "CSE", "")) != null);
        System.out.println("== M2 collections ==");
        System.out.println("   dup email   -> " + expect(DuplicateRecordException.class, () -> us.registerStudent("Other", "ASHA@college.edu", "pass123", "CSE", "")));
        check("duplicate email (case-insensitive) rejected", expect(DuplicateRecordException.class, () -> us.registerStudent("Other", "ASHA@college.edu", "pass123", "CSE", "")) != null);
        Student rohan = us.registerStudent("Rohan", "rohan@college.edu", "pass123", "AIML", "");
        Student meera = us.registerStudent("Meera", "meera@college.edu", "pass123", "ECE", "");
        Student dev = us.registerStudent("Dev", "dev@college.edu", "pass123", "IT", "");
        Student priya = us.registerStudent("Priya", "priya@college.edu", "pass123", "CSE", "");
        check("search by ID works / unknown ID -> null", us.findById(rohan.getId()) == rohan && us.findById(999) == null);
        check("filter by department CSE = Asha+Priya", us.filterStudentsByDepartment("cse").size() == 2);
        check("login ok / wrong password rejected", us.authenticate("rohan@college.edu", "pass123") == rohan
                && expect(InvalidUserException.class, () -> us.authenticate("rohan@college.edu", "nope")) != null);
        Skill java = ss.addSkill("Java", "Programming"); Skill py = ss.addSkill("Python", "Programming");
        check("duplicate skill name (any case) rejected", expect(DuplicateRecordException.class, () -> ss.addSkill("JAVA", "x")) != null);
        check("skill search by name case-insensitive", ss.findByName("jAvA") == java && ss.findByName("Go") == null);
        ss.declareSkill(asha.getId(), java, SkillType.TEACH, Proficiency.ADVANCED);
        check("same skill declared twice as TEACH rejected", expect(DuplicateRecordException.class, () -> ss.declareSkill(asha.getId(), java, SkillType.TEACH, Proficiency.BEGINNER)) != null);
        check("TEACH and LEARN same skill allowed", ss.declareSkill(asha.getId(), java, SkillType.LEARN, null) != null);
        ss.declareSkill(rohan.getId(), java, SkillType.LEARN, null);
        ss.declareSkill(dev.getId(), py, SkillType.TEACH, Proficiency.INTERMEDIATE);
        ss.declareSkill(dev.getId(), java, SkillType.TEACH, Proficiency.BEGINNER);   // so Java has 2 teachers for sorting
        asha.setAverageRating(4.8); asha.setReviewCount(5); dev.setAverageRating(4.2); dev.setReviewCount(5);
        List<Student> teachers = ms.findTeachers(java);
        check("Java teachers sorted by rating DESC: Asha(4.8), Dev(4.2)", teachers.size()==2 && teachers.get(0)==asha && teachers.get(1)==dev);
        asha.setAverageRating(0); asha.setReviewCount(0);   // ratings must now come from reviews

        System.out.println("== M1/M2 booking rules ==");
        LocalDateTime slot = LocalDateTime.now().plusDays(2).withHour(16).withMinute(0).withSecond(0).withNano(0);
        Booking b1 = bs.createBooking(rohan.getId(), asha.getId(), java.getId(), slot, 1.0);
        check("valid request -> REQUESTED", b1.getStatus() == BookingStatus.REQUESTED);
        System.out.println("   dup request -> " + expect(DuplicateRecordException.class, () -> bs.createBooking(rohan.getId(), asha.getId(), java.getId(), slot.plusDays(1), 1.0)));
        check("learner cannot hold 2 active requests for same skill", expect(DuplicateRecordException.class, () -> bs.createBooking(rohan.getId(), dev.getId(), java.getId(), slot.plusDays(1), 1.0)) != null);
        System.out.println("   not teacher -> " + expect(BusinessRuleException.class, () -> bs.createBooking(meera.getId(), priya.getId(), java.getId(), slot, 1.0)));
        check("teacher must teach the skill", expect(BusinessRuleException.class, () -> bs.createBooking(meera.getId(), priya.getId(), java.getId(), slot, 1.0)) != null);
        check("past slot rejected", expect(BusinessRuleException.class, () -> bs.createBooking(meera.getId(), asha.getId(), java.getId(), LocalDateTime.now().minusDays(1), 1.0)) != null);
        Booking b2 = bs.createBooking(meera.getId(), asha.getId(), java.getId(), slot, 1.0);   // Meera requests SAME slot (allowed until confirmed)
        check("two learners may REQUEST same slot", b2.getStatus() == BookingStatus.REQUESTED);
        check("learner cannot accept own booking", expect(BusinessRuleException.class, () -> bs.changeStatus(rohan.getId(), b1.getId(), BookingStatus.CONFIRMED, false)) != null);
        check("rollback path: failure leaves status REQUESTED and slot free", expect(SQLException.class, () -> bs.changeStatus(asha.getId(), b1.getId(), BookingStatus.CONFIRMED, true)) != null
                && b1.getStatus() == BookingStatus.REQUESTED);
        bs.changeStatus(asha.getId(), b1.getId(), BookingStatus.CONFIRMED, false);
        check("accept -> CONFIRMED", b1.getStatus() == BookingStatus.CONFIRMED);
        check("clashing request auto-DECLINED", b2.getStatus() == BookingStatus.DECLINED && bs.getLastAutoDeclined().size() == 1);
        System.out.println("   new request on confirmed slot -> " + expect(SlotUnavailableException.class, () -> bs.createBooking(dev.getId(), asha.getId(), java.getId(), slot, 1.0)));
        check("slot already confirmed -> SlotUnavailable", expect(SlotUnavailableException.class, () -> bs.createBooking(dev.getId(), asha.getId(), java.getId(), slot, 1.0)) != null);
        check("DECLINED booking cannot be confirmed", expect(BusinessRuleException.class, () -> bs.changeStatus(asha.getId(), b2.getId(), BookingStatus.CONFIRMED, false)) != null);
        check("review before COMPLETED rejected", expect(BusinessRuleException.class, () -> rs.submitReview(rohan.getId(), b1.getId(), 5, "x")) != null);
        bs.changeStatus(asha.getId(), b1.getId(), BookingStatus.COMPLETED, false);
        Booking bx = bs.createBooking(dev.getId(), asha.getId(), java.getId(), slot, 1.0);
        check("slot is free again after COMPLETED (new request on same slot accepted)", bx.getStatus() == BookingStatus.REQUESTED);
        bs.changeStatus(dev.getId(), bx.getId(), BookingStatus.CANCELLED, false);
        check("rating 0 / 6 / null rejected", expect(BusinessRuleException.class, () -> rs.submitReview(rohan.getId(), b1.getId(), 0, "x")) != null
                && expect(BusinessRuleException.class, () -> rs.submitReview(rohan.getId(), b1.getId(), 6, "x")) != null
                && expect(BusinessRuleException.class, () -> rs.submitReview(rohan.getId(), b1.getId(), null, "x")) != null);
        check("only the learner may review", expect(BusinessRuleException.class, () -> rs.submitReview(meera.getId(), b1.getId(), 5, "x")) != null);
        rs.submitReview(rohan.getId(), b1.getId(), 5, "Great");
        check("rating recalculated from reviews: Asha 5.0 (1)", asha.getAverageRating() == 5.0 && asha.getReviewCount() == 1);
        System.out.println("   2nd review -> " + expect(DuplicateRecordException.class, () -> rs.submitReview(rohan.getId(), b1.getId(), 4, "again")));
        check("second review for same booking rejected", expect(DuplicateRecordException.class, () -> rs.submitReview(rohan.getId(), b1.getId(), 4, "again")) != null);
        Booking b3 = bs.createBooking(dev.getId(), asha.getId(), java.getId(), slot.plusDays(5), 1.0);
        bs.changeStatus(asha.getId(), b3.getId(), BookingStatus.CONFIRMED, false);
        bs.changeStatus(dev.getId(), b3.getId(), BookingStatus.CANCELLED, false);
        Booking b4 = bs.createBooking(meera.getId(), asha.getId(), java.getId(), slot.plusDays(5), 1.0);
        check("cancelled slot can be booked again", b4.getStatus() == BookingStatus.REQUESTED);
        check("delete user with bookings is refused", expect(BusinessRuleException.class, () -> us.deleteUser(asha.getId())) != null);
        Student temp = us.registerStudent("Temp User", "temp@college.edu", "pass123", "IT", "");
        us.deleteUser(temp.getId());
        check("delete user without history works", us.findById(temp.getId()) == null && us.findByEmail("temp@college.edu") == null);
        System.out.println("== reports ==");
        ReportService rep = new ReportService(us, bs, ms);
        System.out.println(rep.bookingStatusReport()); System.out.println(rep.topTeachersReport(5));
        System.out.println("\nRESULT: " + pass + " passed, " + fail + " failed");
    }
}
