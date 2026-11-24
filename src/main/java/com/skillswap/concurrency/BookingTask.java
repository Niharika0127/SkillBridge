package com.skillswap.concurrency;

import com.skillswap.exception.SlotUnavailableException;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * One learner's attempt to reserve a teacher's slot. Implements Runnable, so it can be handed to
 * "new Thread(task)". Calling thread.start() creates a NEW thread that then calls run();
 * calling run() directly would just execute it in the CURRENT thread (no concurrency).
 */
public class BookingTask implements Runnable {
    private final SlotManager slotManager;
    private final boolean useSynchronizedMethod;
    private final String learnerName;
    private final int teacherId;
    private final LocalDateTime slot;
    private final long arrivalDelayMillis;
    private final AtomicInteger confirmedCount;
    private final AtomicInteger rejectedCount;

    public BookingTask(SlotManager slotManager, boolean useSynchronizedMethod, String learnerName, int teacherId,
                       LocalDateTime slot, long arrivalDelayMillis,
                       AtomicInteger confirmedCount, AtomicInteger rejectedCount) {
        this.slotManager = slotManager;
        this.useSynchronizedMethod = useSynchronizedMethod;
        this.learnerName = learnerName;
        this.teacherId = teacherId;
        this.slot = slot;
        this.arrivalDelayMillis = arrivalDelayMillis;
        this.confirmedCount = confirmedCount;
        this.rejectedCount = rejectedCount;
    }

    @Override
    public void run() {
        String thread = Thread.currentThread().getName();
        try {
            Thread.sleep(arrivalDelayMillis);                // simulate the request arriving a little later
            System.out.println("[" + thread + "] " + learnerName + " is requesting the slot...");
            if (useSynchronizedMethod) {
                slotManager.reserve(teacherId, slot);
            } else {
                slotManager.reserveUnsafe(teacherId, slot);
            }
            confirmedCount.incrementAndGet();                // atomic counter, safe across threads
            System.out.println("[" + thread + "] CONFIRMED -> " + learnerName + " got the slot");
        } catch (SlotUnavailableException e) {
            rejectedCount.incrementAndGet();
            System.out.println("[" + thread + "] REJECTED  -> " + learnerName + ": " + e.getMessage());
        } catch (InterruptedException e) {
            // sleep()/wait() throw this when another thread calls interrupt(); restore the flag and stop.
            Thread.currentThread().interrupt();
            System.out.println("[" + thread + "] INTERRUPTED -> " + learnerName + " withdrew the request");
        }
    }
}
