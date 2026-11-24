package com.skillswap.service;

import com.skillswap.dao.BookingDAO;
import com.skillswap.dao.ReviewDAO;
import com.skillswap.exception.DuplicateRecordException;
import com.skillswap.exception.SkillSwapException;
import com.skillswap.model.Booking;
import com.skillswap.model.BookingStatus;
import com.skillswap.model.Proficiency;
import com.skillswap.model.Review;
import com.skillswap.model.Skill;
import com.skillswap.model.SkillType;
import com.skillswap.model.Student;

import java.sql.SQLException;
import java.time.LocalDateTime;

/**
 * Inserts the demonstration data (Asha, Rohan, Meera, Dev, Priya) into MySQL.
 * It is IDEMPOTENT: running it twice does not create duplicates.
 *
 * Ratings are NOT hard-coded: for each teacher a few COMPLETED past bookings with real review rows
 * are stored, and the rating shown in the app is the average calculated from those rows
 * (Asha 5,5,5,5,4 = 4.8 | Dev 4,4,5,4,4 = 4.2 | Priya 5,4 = 4.5).
 * All students get the password  pass123 .
 */
public class SampleDataLoader {
    private static final String PASSWORD = "pass123";

    private final UserService userService;
    private final SkillService skillService;
    private final BookingService bookingService;
    private final BookingDAO bookingDAO;
    private final ReviewDAO reviewDAO;

    public SampleDataLoader(UserService userService, SkillService skillService, BookingService bookingService,
                            BookingDAO bookingDAO, ReviewDAO reviewDAO) {
        this.userService = userService;
        this.skillService = skillService;
        this.bookingService = bookingService;
        this.bookingDAO = bookingDAO;
        this.reviewDAO = reviewDAO;
    }

    public String load() throws SkillSwapException, SQLException {
        Student asha = student("Asha", "asha@college.edu", "CSE", "Happy to teach Java.");
        Student rohan = student("Rohan", "rohan@college.edu", "AIML", "Wants to learn Java.");
        Student meera = student("Meera", "meera@college.edu", "ECE", "Wants to learn Python.");
        Student dev = student("Dev", "dev@college.edu", "IT", "Python tutor.");
        Student priya = student("Priya", "priya@college.edu", "CSE", "SQL mentor.");

        Skill java = skill("Java", "Programming");
        Skill python = skill("Python", "Programming");
        Skill sql = skill("SQL", "Databases");

        declare(asha, java, SkillType.TEACH, Proficiency.ADVANCED);
        declare(rohan, java, SkillType.LEARN, null);
        declare(meera, python, SkillType.LEARN, null);
        declare(dev, python, SkillType.TEACH, Proficiency.INTERMEDIATE);
        declare(priya, sql, SkillType.TEACH, Proficiency.ADVANCED);

        int created = 0;
        created += history(asha, java, new int[]{5, 5, 5, 5, 4}, rohan, meera, 10);
        created += history(dev, python, new int[]{4, 4, 5, 4, 4}, meera, rohan, 30);
        created += history(priya, sql, new int[]{5, 4}, rohan, meera, 50);

        bookingService.loadFromDatabase();
        for (Student t : new Student[]{asha, dev, priya}) {
            userService.refreshRating(t.getId());
        }
        return "Sample data ready: 5 students, 3 skills, teach/learn links, " + created
                + " completed sessions with reviews. Student password: " + PASSWORD;
    }

    private Student student(String name, String email, String dept, String bio) throws SkillSwapException, SQLException {
        Student existing = (Student) userService.findByEmail(email);
        return existing != null ? existing : userService.registerStudent(name, email, PASSWORD, dept, bio);
    }

    private Skill skill(String name, String category) throws SkillSwapException, SQLException {
        Skill existing = skillService.findByName(name);
        return existing != null ? existing : skillService.addSkill(name, category);
    }

    private void declare(Student s, Skill skill, SkillType type, Proficiency level) throws SQLException {
        try {
            skillService.declareSkill(s.getId(), skill, type, level);
        } catch (DuplicateRecordException e) {
            // already declared in an earlier run - fine
        }
    }

    /** Stores completed past bookings + one review each, only if the teacher has no reviews yet. */
    private int history(Student teacher, Skill skill, int[] ratings, Student learnerA, Student learnerB, int daysAgo)
            throws SQLException {
        if (teacher.getReviewCount() > 0) {
            return 0;
        }
        String[] comments = {"Very clear explanations", "Patient and well prepared", "Great examples", "Helpful session", "Good, a bit fast"};
        for (int i = 0; i < ratings.length; i++) {
            Student learner = (i % 2 == 0) ? learnerA : learnerB;
            LocalDateTime slot = LocalDateTime.now().minusDays(daysAgo + i).withHour(10).withMinute(0).withSecond(0).withNano(0);
            Booking b = new Booking(0, teacher.getId(), learner.getId(), skill.getId(), slot, Double.valueOf(1.0), BookingStatus.COMPLETED);
            b.setId(bookingDAO.insert(b));
            reviewDAO.insert(new Review(0, b.getId(), learner.getId(), Integer.valueOf(ratings[i]), comments[i % comments.length]));
        }
        return ratings.length;
    }
}
