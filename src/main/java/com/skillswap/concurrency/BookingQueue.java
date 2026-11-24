package com.skillswap.concurrency;

import java.util.LinkedList;

/**
 * Bounded shared buffer for the PRODUCER-CONSUMER problem, built with synchronized + wait() + notifyAll().
 *
 * - wait() must be called while HOLDING the monitor (inside synchronized), otherwise
 *   IllegalMonitorStateException is thrown. wait() releases the lock while sleeping.
 * - wait() is always inside  while(condition)  - never "if" - because a thread can wake up
 *   spuriously, or another thread may have changed the state again before it re-acquires the lock.
 */
public class BookingQueue {
    private final LinkedList<BookingRequest> queue = new LinkedList<>();
    private final int capacity;

    public BookingQueue(int capacity) {
        this.capacity = capacity;
    }

    /** Producer side: blocks while the queue is full. */
    public synchronized void put(BookingRequest request) throws InterruptedException {
        while (queue.size() == capacity) {
            System.out.println("   [" + Thread.currentThread().getName() + "] queue FULL (" + capacity
                    + ") - producer waits");
            wait();
        }
        queue.addLast(request);
        notifyAll();                      // wake consumers waiting for work
    }

    /** Consumer side: blocks while the queue is empty. */
    public synchronized BookingRequest take() throws InterruptedException {
        while (queue.isEmpty()) {
            System.out.println("   [" + Thread.currentThread().getName() + "] queue EMPTY - consumer waits");
            wait();
        }
        BookingRequest request = queue.removeFirst();
        notifyAll();                      // wake a producer waiting for free space
        return request;
    }

    public synchronized int size() {
        return queue.size();
    }
}
