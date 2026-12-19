package dev.mvlcak.useractivity.dispatch;

import dev.mvlcak.useractivity.command.Command;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.handler.RecordingCommandHandler;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CommandDispatcherTest {

    private static final int LANES = 4;

    @Test
    void commandsOfSameUserRunInSubmissionOrder() {
        int users = 50;
        var handler = new RecordingCommandHandler();
        List<Command> submitted = new ArrayList<>();

        try (var dispatcher = new CommandDispatcher(handler, LANES)) {
            for (int i = 0; i < 100; i++) {
                for (int u = 0; u < users; u++) {
                    Command command = i % 2 == 0 ? new Command.Login(user(u)) : new Command.DataModify(user(u));
                    submitted.add(command);
                    dispatcher.submit(command);
                }
            }
        }

        for (int u = 0; u < users; u++) {
            var expected = commandsOf(submitted, user(u));
            var actual = commandsOf(handler.handled(), user(u));
            assertEquals(expected.size(), actual.size());
            for (int i = 0; i < expected.size(); i++) {
                assertSame(expected.get(i), actual.get(i));
            }
        }
    }

    @Test
    void statsSeesEveryEarlierCommandAndNoLaterOne() {
        var userCommandsHandled = new AtomicInteger();
        var seenByStats = new AtomicInteger(-1);
        var handler = new RecordingCommandHandler(command -> {
            if (command instanceof Command.Stats) {
                seenByStats.set(userCommandsHandled.get());
            } else {
                userCommandsHandled.incrementAndGet();
            }
        });

        try (var dispatcher = new CommandDispatcher(handler, LANES)) {
            for (int i = 0; i < 1_000; i++) {
                dispatcher.submit(new Command.DataModify(user(i % 37)));
            }
            dispatcher.submit(new Command.Stats());
            for (int i = 0; i < 1_000; i++) {
                dispatcher.submit(new Command.DataModify(user(i % 37)));
            }
        }

        assertEquals(1_000, seenByStats.get());
        assertEquals(2_000, userCommandsHandled.get());
    }

    @Test
    void statsIsHandledOncePerSubmissionNotOncePerLane() {
        var handler = new RecordingCommandHandler();

        try (var dispatcher = new CommandDispatcher(handler, LANES)) {
            dispatcher.submit(new Command.Stats());
            dispatcher.submit(new Command.Stats());
        }

        assertEquals(List.of(new Command.Stats(), new Command.Stats()), handler.handled());
    }

    /**
     * Each STATS queues a barrier on every lane. If two threads submitted STATS at the same time and their barriers
     * were queued in different orders on different lanes, each lane would wait at a different barrier forever.
     */
    @Test
    void concurrentStatsSubmissionsDoNotDeadlock() throws Exception {
        int submitters = 8;
        int statsPerSubmitter = 500;
        var handler = new RecordingCommandHandler();
        var dispatcher = new CommandDispatcher(handler, LANES);
        var start = new CountDownLatch(1);

        try (var threads = Executors.newFixedThreadPool(submitters)) {
            List<Future<?>> submissions = new ArrayList<>();
            for (int t = 0; t < submitters; t++) {
                submissions.add(threads.submit(() -> {
                    start.await();
                    for (int i = 0; i < statsPerSubmitter; i++) {
                        dispatcher.submit(new Command.Stats());
                    }
                    return null;
                }));
            }
            start.countDown();
            for (var submission : submissions) {
                submission.get();
            }
        }

        assertTimeoutPreemptively(Duration.ofSeconds(10), dispatcher::close,
                "dispatcher did not finish: concurrent STATS barriers deadlocked the lanes");
        assertEquals(submitters * statsPerSubmitter, handler.handled().size());
    }

    @Test
    void failingCommandsDoNotStopLaterCommands() {
        var failing = new Command.Login(user(0));
        var alice = new Command.Login(new UserId("alice"));
        var handler = new RecordingCommandHandler(command -> {
            if (command.equals(failing) || command instanceof Command.Stats) {
                throw new IllegalStateException("simulated failure");
            }
        });

        // a single lane: the later command shares the thread of the failing ones
        try (var dispatcher = new CommandDispatcher(handler, 1)) {
            dispatcher.submit(failing);
            dispatcher.submit(new Command.Stats());
            dispatcher.submit(alice);
        }

        assertEquals(List.of(alice), handler.handled());
    }

    @Test
    void submitDoesNotWaitForProcessingButCloseDoes() {
        var release = new CountDownLatch(1);
        var handler = new RecordingCommandHandler(_ -> awaitQuietly(release));

        try (var dispatcher = new CommandDispatcher(handler, LANES)) {
            for (int i = 0; i < 100; i++) {
                dispatcher.submit(new Command.Login(user(i)));
            }
            // every handler call is still blocked, yet all submits have returned
            assertTrue(handler.handled().isEmpty());
            release.countDown();
        }

        assertEquals(100, handler.handled().size());
    }

    @Test
    void rejectsExit() {
        try (var dispatcher = new CommandDispatcher(new RecordingCommandHandler(), LANES)) {
            var command = new Command.Exit();
            assertThrows(IllegalArgumentException.class, () -> dispatcher.submit(command));
        }
    }

    @Test
    void rejectsLaneCountBelowOne() {
        var handler = new RecordingCommandHandler();
        assertThrows(IllegalArgumentException.class, () -> new CommandDispatcher(handler, 0));
    }

    private static UserId user(int i) {
        return new UserId("user-" + i);
    }

    private static List<Command> commandsOf(List<Command> commands, UserId user) {
        return commands.stream()
                .filter(c -> c instanceof Command.UserCommand uc && uc.userId().equals(user))
                .toList();
    }

    private static void awaitQuietly(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException("latch was never released");
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }
}
