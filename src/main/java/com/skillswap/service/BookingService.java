package com.skillswap.service;

import com.skillswap.concurrency.SlotManager;
import com.skillswap.dao.BookingDAO;
import com.skillswap.exception.BusinessRuleException;
import com.skillswap.exception.DuplicateRecordException;
import com.skillswap.exception.SkillSwapException;
import com.skillswap.exception.SlotUnavailableException;
import com.skillswap.model.Booking;
import com.skillswap.model.BookingStatus;
import com.skillswap.model.Message;
import com.skillswap.model.Skill;
import com.skillswap.model.Student;
import com.skillswap.model.User;
import com.skillswap.util.DateUtil;

import java.sql.SQLException;
import java.net.URI;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Booking rules: creating requests, status changes, conflict prevention.
 * Methods are synchronized because the Producer-Consumer demo calls them from a
 * worker thread
 * while the console thread may also use them. Slot reservation goes through the
 * shared SlotManager.
 *
 * Documented assumptions:
 * - A "slot" is the exact start date-time of a session.
 * - Only CONFIRMED bookings occupy a teacher's slot. DECLINED / CANCELLED /
 * COMPLETED free it.
 * - Several learners may REQUEST the same slot; when the teacher confirms one,
 * the others for
 * that slot are automatically DECLINED with a notification.
 */
public class BookingService {
    private final BookingDAO bookingDAO;
    private final UserService userService;
    private final SkillService skillService;
    private final SlotManager slotManager;
    private final List<Booking> bookings = new ArrayList<>();
    private List<Booking> lastAutoDeclined = new ArrayList<>();

    public BookingService(BookingDAO bookingDAO, UserService userService, SkillService skillService,
            SlotManager slotManager) {
        this.bookingDAO = bookingDAO;
        this.userService = userService;
        this.skillService = skillService;
        this.slotManager = slotManager;
    }

    public synchronized void loadFromDatabase() throws SQLException {
        bookings.clear();
        slotManager.clear();
        for (Booking b : bookingDAO.findAll()) {
            bookings.add(b);
            if (b.getStatus() == BookingStatus.CONFIRMED) {
                slotManager.restore(b.getTeacherId(), b.getScheduledAt());
            }
        }
    }

    /**
     * Refreshes bookings from the shared MySQL database.
     * Used when multiple application instances are running.
     */
    public synchronized void refreshBookings() throws SQLException {
        loadFromDatabase();
    }
    
   


    public synchronized Booking createBooking(int learnerId, int teacherId, int skillId, LocalDateTime slot,
            double hours)
            throws SkillSwapException, SQLException {
            refreshBookings();
        User learner = userService.getById(learnerId);
        User teacher = userService.getById(teacherId);
        if (!(learner instanceof Student) || !(teacher instanceof Student)) {
            throw new BusinessRuleException("Both learner and teacher must be students.");
        }
        if (learnerId == teacherId) {
            throw new BusinessRuleException("You cannot book a session with yourself.");
        }
        Skill skill = skillService.findById(skillId);
        if (skill == null) {
            throw new BusinessRuleException("Skill not found.");
        }
        if (!skillService.teaches(teacherId, skillId)) { // rule 5
            throw new BusinessRuleException(teacher.getName() + " does not teach " + skill.getName() + ".");
        }
        if (slot == null || !slot.isAfter(LocalDateTime.now())) {
            throw new BusinessRuleException("The session must be in the future.");
        }
        if (hours < 0.5 || hours > 8) {
            throw new BusinessRuleException("Duration must be between 0.5 and 8 hours.");
        }
        for (Booking existing : bookings) { // rule 7
            if (existing.getLearnerId() == learnerId && existing.getSkillId() == skillId && existing.isActive()) {
                throw new DuplicateRecordException("You already have an active request for " + skill.getName()
                        + " (booking #" + existing.getId() + ").");
            }
        }
        if (slotManager.isReserved(teacherId, slot)) { // rule 6
            throw new SlotUnavailableException("Teacher is already booked for " + DateUtil.format(slot)
                    + ". Please choose another time.");
        }
        Booking booking = new Booking(0, teacherId, learnerId, skillId, slot, Double.valueOf(hours),
                BookingStatus.REQUESTED);
        booking.setId(bookingDAO.insert(booking));
        booking.setTeacherName(teacher.getName());
        booking.setLearnerName(learner.getName());
        booking.setSkillName(skill.getName());
        bookings.add(booking);
        return booking;
    }

    /**
     * Changes a booking's status. Allowed: REQUESTED->CONFIRMED/DECLINED/CANCELLED,
     * CONFIRMED->COMPLETED/CANCELLED.
     * Teacher: confirm, decline, complete. Teacher or learner: cancel.
     * The DB update + notification message run in ONE transaction (BookingDAO).
     * 
     * @param simulateFailure true only for the transaction-rollback demonstration
     */
    public synchronized Booking changeStatus(int actorId, int bookingId, BookingStatus target, boolean simulateFailure)
            throws SkillSwapException, SQLException {
             // Fetch latest booking data from MySQL
    refreshBookings();
    
        lastAutoDeclined = new ArrayList<>();
        Booking booking = findById(bookingId);
        if (booking == null) {
            throw new BusinessRuleException("No booking found with ID " + bookingId + ".");
        }
        boolean isTeacher = actorId == booking.getTeacherId();
        boolean isLearner = actorId == booking.getLearnerId();
        if (!isTeacher && !isLearner) {
            throw new BusinessRuleException("You are not part of booking #" + bookingId + ".");
        }
        if (!booking.getStatus().canTransitionTo(target)) {
            throw new BusinessRuleException("A " + booking.getStatus() + " booking cannot become " + target + ".");
        }
        if (target != BookingStatus.CANCELLED && !isTeacher) {
            throw new BusinessRuleException("Only the teacher can set a booking to " + target + ".");
        }

        boolean reservedNow = false;
        if (target == BookingStatus.CONFIRMED) {
            slotManager.reserve(booking.getTeacherId(), booking.getScheduledAt()); // synchronized check-and-reserve
            reservedNow = true;
        }
        int otherPerson = isTeacher ? booking.getLearnerId() : booking.getTeacherId();
        Message note = new Message(0, actorId, otherPerson, bookingId,
                "Booking #" + bookingId + " (" + booking.getSkillName() + ", "
                        + DateUtil.format(booking.getScheduledAt())
                        + ") is now " + target + ".");
        try {
            bookingDAO.updateStatusWithNotification(bookingId, target, note, simulateFailure);
        } catch (SQLException e) {
            if (reservedNow) {
                slotManager.release(booking.getTeacherId(), booking.getScheduledAt()); // undo the in-memory reservation
            }
            if (e instanceof SQLIntegrityConstraintViolationException && target == BookingStatus.CONFIRMED) {
                throw new SlotUnavailableException(
                        "Teacher already has a confirmed booking for this slot (database check).");
            }
            throw e;
        }
        boolean leavingConfirmed = booking.getStatus() == BookingStatus.CONFIRMED
                && (target == BookingStatus.CANCELLED || target == BookingStatus.COMPLETED);
        if (leavingConfirmed) { // only CONFIRMED bookings occupy a slot
            slotManager.release(booking.getTeacherId(), booking.getScheduledAt());
        }
        booking.setStatus(target);
        if (target == BookingStatus.CONFIRMED) {
            declineClashingRequests(booking);
        }
        return booking;
    }

    /**
     * After confirming one request, other REQUESTED bookings for the same teacher +
     * slot are declined.
     */
    private void declineClashingRequests(Booking confirmed) {
        for (Booking other : new ArrayList<>(bookings)) {
            boolean clash = other.getId() != confirmed.getId()
                    && other.getStatus() == BookingStatus.REQUESTED
                    && other.getTeacherId() == confirmed.getTeacherId()
                    && other.getScheduledAt().equals(confirmed.getScheduledAt());
            if (clash) {
                Message note = new Message(0, confirmed.getTeacherId(), other.getLearnerId(), other.getId(),
                        "Booking #" + other.getId() + " was declined automatically: the teacher is already booked for "
                                + DateUtil.format(other.getScheduledAt()) + ".");
                try {
                    bookingDAO.updateStatusWithNotification(other.getId(), BookingStatus.DECLINED, note, false);
                    other.setStatus(BookingStatus.DECLINED);
                    lastAutoDeclined.add(other);
                } catch (SQLException e) {
                    System.out.println(
                            "Warning: could not auto-decline booking #" + other.getId() + ": " + e.getMessage());
                }
            }
        }
    }

    /**
     * Save a Google Meet URL for a confirmed booking. Only its teacher may share
     * it.
     */
    public synchronized Booking shareMeetingLink(int actorId, int bookingId, String link)
            throws SkillSwapException, SQLException {
        Booking booking = findById(bookingId);
        if (booking == null) {
            throw new BusinessRuleException("No booking found with ID " + bookingId + ".");
        }
        if (actorId != booking.getTeacherId()) {
            throw new BusinessRuleException("Only the teacher of this booking can share the meeting link.");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new BusinessRuleException("You can share a meeting link only for a CONFIRMED booking.");
        }
        if (link == null || link.isBlank()) {
            throw new BusinessRuleException("Meeting link cannot be empty.");
        }
        try {
            URI uri = URI.create(link.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || !"meet.google.com".equalsIgnoreCase(uri.getHost())) {
                throw new IllegalArgumentException("Not a Google Meet URL");
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(
                    "Enter a valid Google Meet link, e.g. https://meet.google.com/abc-defg-hij.");
        }

        String cleanLink = link.trim();
        bookingDAO.updateMeetingLink(bookingId, actorId, cleanLink);
        booking.setMeetingLink(cleanLink);
        return booking;
    }

    /**
     * Bookings automatically declined by the most recent changeStatus(...) call.
     */
    public synchronized List<Booking> getLastAutoDeclined() {
        return new ArrayList<>(lastAutoDeclined);
    }

    public synchronized Booking findById(int id) {
        for (Booking b : bookings) {
            if (b.getId() == id) {
                return b;
            }
        }
        return null;
    }

    public synchronized List<Booking> getAll() {
        return new ArrayList<>(bookings);
    }

    public synchronized List<Booking> getForUser(int userId) {
        List<Booking> result = new ArrayList<>();
        for (Booking b : bookings) {
            if (b.getTeacherId() == userId || b.getLearnerId() == userId) {
                result.add(b);
            }
        }
        return result;
    }
}
