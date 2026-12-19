package dev.mvlcak.useractivity.dispatch;

import dev.mvlcak.useractivity.command.Command;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.handler.CommandHandler;
import dev.mvlcak.useractivity.repository.RepositoryException;

import java.util.List;
import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.IntStream;

/**
 * Processes commands asynchronously on a fixed number of lanes, each a single-thread executor.
 * <ul>
 *     <li>Commands of one user always go to the same lane, so they run in the order they were submitted.</li>
 *     <li>Commands of different users may go to different lanes and run concurrently.</li>
 *     <li>{@code STATS} runs once all commands submitted before it have finished, and before any command
 *     submitted after it starts.</li>
 * </ul>
 * {@link #submit(Command)} never waits for a command to run. {@link #close()} waits until every submitted
 * command has finished.
 */
public class CommandDispatcher implements AutoCloseable {

    private static final Logger log = Logger.getLogger(CommandDispatcher.class.getName());

    private final CommandHandler commandHandler;
    private final List<ExecutorService> lanes;

    public CommandDispatcher(CommandHandler commandHandler, int laneCount) {
        if (laneCount < 1) {
            throw new IllegalArgumentException("laneCount must be at least 1, was " + laneCount);
        }
        this.commandHandler = commandHandler;
        this.lanes = IntStream.range(0, laneCount)
                // Platform threads: H2 runs in memory, so lanes are CPU-bound and few; virtual threads would add nothing.
                .mapToObj(i -> Executors.newSingleThreadExecutor(
                        Thread.ofPlatform().name("command-lane-" + i).factory()))
                .toList();
    }

    public void submit(Command command) {
        switch (command) {
            case Command.UserCommand c -> laneOf(c.userId()).execute(() -> process(c));
            case Command.Stats s -> submitBarrier(() -> process(s));
            case Command.Exit _ -> throw new IllegalArgumentException("EXIT is handled by the reader, not dispatched");
        }
    }

    private ExecutorService laneOf(UserId userId) {
        return lanes.get(Math.floorMod(userId.hashCode(), lanes.size()));
    }

    /**
     * Queues a barrier on every lane. When the last lane reaches it, {@code action} runs once, in that lane's
     * thread, while all other lanes wait. So it sees every command queued before the barrier and none queued after.
     * {@code action} must not throw, or the barrier breaks; {@link #process(Command)} guarantees that.
     */
    private synchronized void submitBarrier(Runnable action) {
        var barrier = new CyclicBarrier(lanes.size(), action);
        for (var lane : lanes) {
            lane.execute(() -> {
                try {
                    barrier.await();
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                } catch (BrokenBarrierException e) {
                    log.log(Level.WARNING, "STATS barrier broken", e);
                }
            });
        }
    }

    /**
     * Runs one command and logs any failure, so a failing command never stops processing of the next ones.
     * This is the single place where command failures are logged.
     */
    private void process(Command command) {
        try {
            commandHandler.handle(command);
        } catch (RepositoryException e) {
            log.log(Level.SEVERE, e, () -> "Command " + command + " failed in the database");
        } catch (RuntimeException e) {
            log.log(Level.SEVERE, e, () -> "Unexpected error while processing " + command);
        }
    }

    /**
     * Stops accepting commands and waits until every submitted command has finished.
     */
    @Override
    public void close() {
        lanes.forEach(ExecutorService::close);
    }
}
