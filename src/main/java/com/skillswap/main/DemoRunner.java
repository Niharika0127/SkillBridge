package com.skillswap.main;

import com.skillswap.concurrency.BookingConsumer;
import com.skillswap.concurrency.BookingProducer;
import com.skillswap.concurrency.BookingQueue;
import com.skillswap.concurrency.BookingRequest;
import com.skillswap.concurrency.BookingTask;
import com.skillswap.concurrency.EligibleTeacherCountTask;
import com.skillswap.concurrency.SlotManager;
import com.skillswap.model.Skill;
import com.skillswap.model.User;
import com.skillswap.util.Display;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Runs the Milestone 3 (threads) and Milestone 4 (producer-consumer + executor) demonstrations. */
class DemoRunner {
    private final AppContext ctx;

    DemoRunner(AppContext ctx) {
        this.ctx = ctx;
    }

    // ===================== MILESTONE 3 =====================

    void runMultithreadingDemo() {
        Display.banner("MULTITHREADING DEMO: 5 LEARNERS, 1 SLOT");
        LocalDateTime slot = LocalDateTime.now().plusDays(1).withHour(16).withMinute(0).withSecond(0).withNano(0);
        int teacherId = 1;
        String[] learners = {"Rohan", "Meera", "Dev", "Priya", "Kiran"};

        System.out.println("\n--- Part 1: WITHOUT synchronization (race condition) ---");
        int unsafeConfirmed = runRound(new SlotManager(), false, teacherId, slot, learners);
        if (unsafeConfirmed > 1) {
            Display.error("RACE CONDITION: " + unsafeConfirmed + " learners 'confirmed' the SAME slot!");
        }

        System.out.println("\n--- Part 2: WITH synchronized reserve() ---");
        int safeConfirmed = runRound(new SlotManager(), true, teacherId, slot, learners);
        if (safeConfirmed == 1) {
            Display.ok("Exactly 1 booking confirmed, 4 rejected. No double booking.");
        } else {
            Display.error("Unexpected result: " + safeConfirmed + " confirmed.");
        }

        System.out.println("\n--- Part 3: start() versus run() ---");
        AtomicInteger c = new AtomicInteger();
        AtomicInteger r = new AtomicInteger();
        BookingTask direct = new BookingTask(new SlotManager(), true, "Direct-Caller", teacherId, slot, 0, c, r);
        System.out.println("Calling run() directly (no new thread is created):");
        direct.run();                                   // prints thread name "main"
        System.out.println("Calling start() creates a new thread which then calls run():");
        Thread viaStart = new Thread(new BookingTask(new SlotManager(), true, "Start-Caller", teacherId, slot, 0, c, r), "Worker-Thread");
        viaStart.start();
        joinQuietly(viaStart);

        System.out.println("\n--- Part 4: interrupt() ---");
        Thread slow = new Thread(new BookingTask(new SlotManager(), true, "Slow-Learner", teacherId, slot, 10_000, c, r), "Slow-Thread");
        slow.start();
        try {
            Thread.sleep(300);                          // main thread sleeps, then loses patience
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("[main] interrupting Slow-Thread (it is sleeping for 10 seconds)...");
        slow.interrupt();
        joinQuietly(slow);
        Display.ok("Multithreading demo finished.");
    }

    /** Starts one thread per learner, waits for all with join(), prints the summary, returns #confirmed. */
    private int runRound(SlotManager manager, boolean safe, int teacherId, LocalDateTime slot, String[] learners) {
        AtomicInteger confirmed = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        Random random = new Random();
        Thread[] threads = new Thread[learners.length];
        for (int i = 0; i < learners.length; i++) {
            BookingTask task = new BookingTask(manager, safe, learners[i], teacherId, slot, random.nextInt(20), confirmed, rejected);
            threads[i] = new Thread(task, "Booking-Thread-" + (i + 1));
        }
        for (Thread t : threads) {
            t.start();                                  // all five threads now compete
        }
        for (Thread t : threads) {
            joinQuietly(t);                             // join(): main waits until this thread finishes
        }
        System.out.println("Result: confirmed=" + confirmed.get() + ", rejected=" + rejected.get());
        return confirmed.get();
    }

    private void joinQuietly(Thread t) {
        try {
            t.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ===================== MILESTONE 4 =====================

    void runProducerConsumerDemo() {
        Display.banner("PRODUCER-CONSUMER + EXECUTOR DEMO");
        User asha = ctx.userService.findByEmail("asha@college.edu");
        User rohan = ctx.userService.findByEmail("rohan@college.edu");
        User meera = ctx.userService.findByEmail("meera@college.edu");
        User dev = ctx.userService.findByEmail("dev@college.edu");
        User priya = ctx.userService.findByEmail("priya@college.edu");
        Skill java = ctx.skillService.findByName("Java");
        Skill python = ctx.skillService.findByName("Python");
        Skill sql = ctx.skillService.findByName("SQL");
        if (asha == null || rohan == null || meera == null || dev == null || priya == null
                || java == null || python == null || sql == null) {
            Display.error("Sample students/skills not found. Use 'Database Operations -> Load sample data' first.");
            return;
        }

        LocalDateTime day3 = LocalDateTime.now().plusDays(3).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime day4 = LocalDateTime.now().plusDays(4).withMinute(0).withSecond(0).withNano(0);
        List<BookingRequest> requests = new ArrayList<>();
        requests.add(new BookingRequest(rohan.getId(), asha.getId(), java.getId(), day3.withHour(16), 1.0, "Rohan -> Asha (Java)"));
        requests.add(new BookingRequest(meera.getId(), dev.getId(), python.getId(), day3.withHour(17), 1.0, "Meera -> Dev (Python)"));
        requests.add(new BookingRequest(rohan.getId(), asha.getId(), java.getId(), day3.withHour(16), 1.0, "Rohan -> Asha (Java) again"));
        requests.add(new BookingRequest(meera.getId(), priya.getId(), sql.getId(), day4.withHour(10), 1.5, "Meera -> Priya (SQL)"));
        requests.add(new BookingRequest(rohan.getId(), dev.getId(), java.getId(), day4.withHour(11), 1.0, "Rohan -> Dev (Java)"));

        BookingQueue queue = new BookingQueue(2);               // small capacity so the producer has to wait
        BookingProducer producer = new BookingProducer(queue, requests);
        BookingConsumer consumer = new BookingConsumer(queue, ctx.bookingService);

        ExecutorService pool = Executors.newFixedThreadPool(3);  // fixed pool of 3 reusable worker threads
        try {
            Future<?> producerDone = pool.submit(producer);      // Runnable -> Future<?>
            Future<?> consumerDone = pool.submit(consumer);

            String[] skillNames = {"Java", "Python", "SQL"};
            List<Future<Integer>> counts = new ArrayList<>();
            for (String name : skillNames) {
                counts.add(pool.submit(new EligibleTeacherCountTask(ctx.matchingService, ctx.skillService.findByName(name))));
            }
            for (int i = 0; i < counts.size(); i++) {
                Integer n = counts.get(i).get();                 // get() blocks until the Callable has finished
                System.out.println(">> Callable result: eligible teachers for " + skillNames[i] + " = " + n);
            }
            producerDone.get();
            consumerDone.get();
            System.out.println("\nSummary: " + consumer.getAccepted() + " request(s) accepted, "
                    + consumer.getRejected() + " rejected by business rules.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Display.error("Demo interrupted.");
        } catch (ExecutionException e) {
            Display.error("A task failed: " + e.getCause());
        } finally {
            pool.shutdown();                                     // no new tasks; running tasks may finish
            try {
                if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                    pool.shutdownNow();
                }
            } catch (InterruptedException e) {
                pool.shutdownNow();
                Thread.currentThread().interrupt();
            }
            System.out.println("ExecutorService terminated: " + pool.isTerminated());
        }
        try {
            ctx.bookingService.loadFromDatabase();               // keep memory in sync with MySQL
        } catch (java.sql.SQLException e) {
            Display.error("Could not refresh bookings: " + e.getMessage());
        }
    }
}
