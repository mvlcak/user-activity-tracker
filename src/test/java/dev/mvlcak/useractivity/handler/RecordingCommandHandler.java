package dev.mvlcak.useractivity.handler;

import dev.mvlcak.useractivity.command.Command;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Test double that records every handled command, in the order the handler saw them.
 * An optional action runs before a command is recorded, e.g. to block, slow down or throw.
 */
public class RecordingCommandHandler extends CommandHandler {

    private final List<Command> handled = new ArrayList<>();
    private final Consumer<Command> beforeRecord;

    public RecordingCommandHandler() {
        this(command -> {
        });
    }

    /**
     * @param beforeRecord runs before each command is recorded, letting a test control the handler, e.g. throw to
     *                     simulate a failure (the command is then not recorded), block on a latch, sleep or count
     */
    public RecordingCommandHandler(Consumer<Command> beforeRecord) {
        super(null);
        this.beforeRecord = beforeRecord;
    }

    @Override
    public void handle(Command command) {
        beforeRecord.accept(command);
        synchronized (handled) {
            handled.add(command);
        }
    }

    /**
     * @return a snapshot of the commands handled so far
     */
    public List<Command> handled() {
        synchronized (handled) {
            return List.copyOf(handled);
        }
    }
}
