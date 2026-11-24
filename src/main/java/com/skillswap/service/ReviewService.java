package com.skillswap.service;

import com.skillswap.dao.ReviewDAO;
import com.skillswap.exception.BusinessRuleException;
import com.skillswap.exception.DuplicateRecordException;
import com.skillswap.exception.SkillSwapException;
import com.skillswap.model.Booking;
import com.skillswap.model.BookingStatus;
import com.skillswap.model.Review;
import com.skillswap.util.InputValidator;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

/** Review rules: only the learner, only COMPLETED bookings, rating 1-5, one review per booking. */
public class ReviewService {
    private final ReviewDAO reviewDAO;
    private final BookingService bookingService;
    private final UserService userService;

    public ReviewService(ReviewDAO reviewDAO, BookingService bookingService, UserService userService) {
        this.reviewDAO = reviewDAO;
        this.bookingService = bookingService;
        this.userService = userService;
    }

    public Review submitReview(int reviewerId, int bookingId, Integer rating, String comment)
            throws SkillSwapException, SQLException {
        Booking booking = bookingService.findById(bookingId);
        if (booking == null) {
            throw new BusinessRuleException("No booking found with ID " + bookingId + ".");
        }
        if (booking.getLearnerId() != reviewerId) {
            throw new BusinessRuleException("Only the learner of booking #" + bookingId + " can review it.");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new BusinessRuleException("Reviews are allowed only for COMPLETED bookings (this one is "
                    + booking.getStatus() + ").");
        }
        int value = InputValidator.validateRating(rating);
        String text = comment == null || comment.isBlank() ? "(no comment)" : comment.trim();
        if (reviewDAO.existsForBooking(bookingId)) {
            throw new DuplicateRecordException("Booking #" + bookingId + " has already been reviewed.");
        }
        Review review = new Review(0, bookingId, reviewerId, Integer.valueOf(value), text);
        try {
            review.setId(reviewDAO.insert(review));
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new DuplicateRecordException("Booking #" + bookingId + " has already been reviewed.");
        }
        userService.refreshRating(booking.getTeacherId());      // teacher's average rating changes
        return review;
    }

    /** COMPLETED bookings of this learner that still have no review. */
    public List<Booking> getReviewableBookings(int learnerId) throws SQLException {
        List<Booking> result = new ArrayList<>();
        for (Booking b : bookingService.getForUser(learnerId)) {
            if (b.getLearnerId() == learnerId && b.getStatus() == BookingStatus.COMPLETED
                    && !reviewDAO.existsForBooking(b.getId())) {
                result.add(b);
            }
        }
        return result;
    }

    public List<Review> getReviewsAboutTeacher(int teacherId) throws SQLException {
        return reviewDAO.findByTeacher(teacherId);
    }

    public List<Review> getReviewsWrittenBy(int reviewerId) throws SQLException {
        return reviewDAO.findByReviewer(reviewerId);
    }
}
