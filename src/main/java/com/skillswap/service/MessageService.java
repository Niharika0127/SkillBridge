package com.skillswap.service;

import com.skillswap.dao.MessageDAO;
import com.skillswap.exception.BusinessRuleException;
import com.skillswap.exception.InvalidUserException;
import com.skillswap.model.Booking;
import com.skillswap.model.Message;
import com.skillswap.util.InputValidator;

import java.sql.SQLException;
import java.util.List;

/** Chat messages between users (stored in MySQL). */
public class MessageService {
    private final MessageDAO messageDAO;
    private final UserService userService;
    private final BookingService bookingService;

    public MessageService(MessageDAO messageDAO, UserService userService, BookingService bookingService) {
        this.messageDAO = messageDAO;
        this.userService = userService;
        this.bookingService = bookingService;
    }

    public Message send(int senderId, int receiverId, Integer bookingId, String body)
            throws InvalidUserException, BusinessRuleException, SQLException {
        userService.getById(receiverId);                       // throws if the receiver does not exist
        if (senderId == receiverId) {
            throw new BusinessRuleException("You cannot send a message to yourself.");
        }
        String text = InputValidator.normalizeText(body, "Message", 1000);
        if (bookingId != null) {
            Booking b = bookingService.findById(bookingId);
            if (b == null) {
                throw new BusinessRuleException("No booking found with ID " + bookingId + ".");
            }
            boolean sameParties = (b.getTeacherId() == senderId && b.getLearnerId() == receiverId)
                    || (b.getLearnerId() == senderId && b.getTeacherId() == receiverId);
            if (!sameParties) {
                throw new BusinessRuleException("Booking #" + bookingId + " is not between you and that user.");
            }
        }
        Message m = new Message(0, senderId, receiverId, bookingId, text);
        m.setId(messageDAO.insert(m));
        return m;
    }

    public List<Message> getMessagesForUser(int userId) throws SQLException {
        return messageDAO.findForUser(userId);
    }

    public List<Message> getConversation(int userA, int userB) throws SQLException {
        return messageDAO.findConversation(userA, userB);
    }
}
