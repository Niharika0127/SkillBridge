package com.skillswap.main;

import com.skillswap.concurrency.SlotManager;
import com.skillswap.dao.BookingDAO;
import com.skillswap.dao.MessageDAO;
import com.skillswap.dao.AvailabilityDAO;
import com.skillswap.dao.NotificationDAO;
import com.skillswap.dao.ReviewDAO;
import com.skillswap.dao.SkillDAO;
import com.skillswap.dao.UserDAO;
import com.skillswap.exception.SkillSwapException;
import com.skillswap.service.BookingService;
import com.skillswap.service.AnalyticsService;
import com.skillswap.service.CsvExportService;
import com.skillswap.service.CsvImportService;
import com.skillswap.service.AvailabilityService;
import com.skillswap.service.NotificationService;
import com.skillswap.service.MatchingService;
import com.skillswap.service.MessageService;
import com.skillswap.service.ReportService;
import com.skillswap.service.ReviewService;
import com.skillswap.service.SampleDataLoader;
import com.skillswap.service.SkillService;
import com.skillswap.service.UserService;
import com.skillswap.util.ConsoleInput;

import java.sql.SQLException;

/**
 * Creates and connects every object once (DAOs -> services) and hands them to the menus.
 * Layers: console menus -> services (rules) -> DAOs (SQL) -> DBConnection -> MySQL.
 */
class AppContext {
    final ConsoleInput in = new ConsoleInput();

    final UserDAO userDAO;
    final SkillDAO skillDAO;
    final BookingDAO bookingDAO;
    final ReviewDAO reviewDAO;
    final MessageDAO messageDAO;
    final AvailabilityDAO availabilityDAO = new AvailabilityDAO();
    final NotificationDAO notificationDAO = new NotificationDAO();

    final SlotManager slotManager = new SlotManager();
    final UserService userService;
    final SkillService skillService;
    final MatchingService matchingService;
    final BookingService bookingService;
    final ReviewService reviewService;
    final MessageService messageService;
    final ReportService reportService;
    final SampleDataLoader sampleDataLoader;
    final AnalyticsService analyticsService;
    final CsvExportService csvExportService = new CsvExportService();
    final CsvImportService csvImportService = new CsvImportService();
    final AvailabilityService availabilityService = new AvailabilityService(availabilityDAO);
    final NotificationService notificationService = new NotificationService(notificationDAO);

    /** Normal start-up: real MySQL-backed DAOs. */
    AppContext() {
        this(new UserDAO(), new SkillDAO(), new BookingDAO(), new ReviewDAO(), new MessageDAO());
    }

    /** DAOs are passed in (dependency injection), so the services never create their own database objects. */
    AppContext(UserDAO userDAO, SkillDAO skillDAO, BookingDAO bookingDAO, ReviewDAO reviewDAO, MessageDAO messageDAO) {
        this.userDAO = userDAO;
        this.skillDAO = skillDAO;
        this.bookingDAO = bookingDAO;
        this.reviewDAO = reviewDAO;
        this.messageDAO = messageDAO;
        this.userService = new UserService(userDAO);
        this.skillService = new SkillService(skillDAO);
        this.matchingService = new MatchingService(userService, skillService);
        this.bookingService = new BookingService(bookingDAO, userService, skillService, slotManager);
        this.reviewService = new ReviewService(reviewDAO, bookingService, userService);
        this.messageService = new MessageService(messageDAO, userService, bookingService);
        this.reportService = new ReportService(userService, bookingService, matchingService);
        this.analyticsService = new AnalyticsService(userService, skillService, bookingService, matchingService);
        this.sampleDataLoader = new SampleDataLoader(userService, skillService, bookingService, bookingDAO, reviewDAO);
    }

    /** (Re)loads every in-memory collection from MySQL - this is what makes data survive restarts. */
    void reloadAll() throws SQLException {
        userService.loadFromDatabase();
        skillService.loadFromDatabase();
        bookingService.loadFromDatabase();
    }

    void start() throws SQLException, SkillSwapException {
        reloadAll();
        userService.ensureAdmin();
    }
}
