package com.skillswap.concurrency;

import com.skillswap.exception.SlotUnavailableException;
import com.skillswap.util.DateUtil;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Keeps track of which teacher time-slots are already reserved (CONFIRMED).
 * One SlotManager object is SHARED by many threads, so it needs protection.
 *
 * CRITICAL SECTION: "check whether the slot is free" + "mark it reserved" must happen as ONE
 * indivisible step (atomicity). Without that, two threads can both see "free" and both reserve it
 * (a RACE CONDITION).   LOCK OBJECT: the SlotManager instance itself (synchronized methods use "this").
 */
public class SlotManager {
    // The set itself is thread-safe, but a check-then-add sequence on it is NOT atomic.
    // That is exactly the lesson of the demo: thread-safe parts do not make a thread-safe whole.
    private final Set<String> reservedSlots = Collections.synchronizedSet(new HashSet<>());

    private static String key(int teacherId, LocalDateTime slot) {
        return teacherId + "@" + slot;
    }

    /** SAFE: synchronized => only one thread at a time may run the check-and-reserve. */
    public synchronized void reserve(int teacherId, LocalDateTime slot) throws SlotUnavailableException {
        String key = key(teacherId, slot);
        if (reservedSlots.contains(key)) {
            throw new SlotUnavailableException("Teacher is already booked for " + DateUtil.format(slot)
                    + ". Please choose another time.");
        }
        reservedSlots.add(key);
    }

    /**
     * UNSAFE on purpose (no synchronization) - used only to DEMONSTRATE the race condition.
     * The sleep widens the gap between "check" and "reserve" so the problem shows up every time.
     */
    public void reserveUnsafe(int teacherId, LocalDateTime slot) throws SlotUnavailableException, InterruptedException {
        String key = key(teacherId, slot);
        if (reservedSlots.contains(key)) {                 // 1. check
            throw new SlotUnavailableException("Teacher is already booked for " + DateUtil.format(slot));
        }
        Thread.sleep(150);                                  // another thread can sneak in here
        reservedSlots.add(key);                             // 2. act (too late - others already passed the check)
    }

    /** Free a slot again (booking cancelled, or the database update failed). */
    public synchronized void release(int teacherId, LocalDateTime slot) {
        reservedSlots.remove(key(teacherId, slot));
    }

    public synchronized boolean isReserved(int teacherId, LocalDateTime slot) {
        return reservedSlots.contains(key(teacherId, slot));
    }

    /** Used when loading CONFIRMED bookings from the database at start-up. */
    public synchronized void restore(int teacherId, LocalDateTime slot) {
        reservedSlots.add(key(teacherId, slot));
    }

    public synchronized void clear() {
        reservedSlots.clear();
    }
}
