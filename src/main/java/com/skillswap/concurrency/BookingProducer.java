package com.skillswap.concurrency;

import java.util.List;

/** Producer: adds booking requests to the shared BookingQueue, then a POISON pill to signal the end. */
public class BookingProducer implements Runnable {
    private final BookingQueue queue;
    private final List<BookingRequest> requests;

    public BookingProducer(BookingQueue queue, List<BookingRequest> requests) {
        this.queue = queue;
        this.requests = requests;
    }

    @Override
    public void run() {
        String thread = Thread.currentThread().getName();
        try {
            for (BookingRequest request : requests) {
                queue.put(request);
                System.out.println("[" + thread + "] PRODUCED  " + request.getLabel());
                Thread.sleep(100);
            }
            queue.put(BookingRequest.POISON);
            System.out.println("[" + thread + "] Producer finished (end marker sent)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("[" + thread + "] Producer interrupted");
        }
    }
}
