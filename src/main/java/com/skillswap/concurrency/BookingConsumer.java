package com.skillswap.concurrency;

import com.skillswap.exception.SkillSwapException;
import com.skillswap.model.Booking;
import com.skillswap.service.BookingService;

import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

/** Consumer: takes requests from the queue and processes each one through the real BookingService (MySQL). */
public class BookingConsumer implements Runnable {
    private final BookingQueue queue;
    private final BookingService bookingService;
    private final AtomicInteger accepted = new AtomicInteger();
    private final AtomicInteger rejected = new AtomicInteger();

    public BookingConsumer(BookingQueue queue, BookingService bookingService) {
        this.queue = queue;
        this.bookingService = bookingService;
    }

    @Override
    public void run() {
        String thread = Thread.currentThread().getName();
        try {
            while (true) {
                BookingRequest request = queue.take();
                if (request == BookingRequest.POISON) {
                    System.out.println("[" + thread + "] Consumer received end marker - stopping");
                    return;
                }
                Thread.sleep(250);                                 // pretend processing takes time
                try {
                    Booking booking = bookingService.createBooking(request.getLearnerId(), request.getTeacherId(),
                            request.getSkillId(), request.getSlot(), request.getHours());
                    accepted.incrementAndGet();
                    System.out.println("[" + thread + "] PROCESSED " + request.getLabel()
                            + " -> booking #" + booking.getId() + " " + booking.getStatus());
                } catch (SkillSwapException | SQLException e) {
                    rejected.incrementAndGet();
                    System.out.println("[" + thread + "] REJECTED  " + request.getLabel() + " -> " + e.getMessage());
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("[" + thread + "] Consumer interrupted");
        }
    }

    public int getAccepted() { return accepted.get(); }
    public int getRejected() { return rejected.get(); }
}
