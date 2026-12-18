package dev.mvlcak.useractivity.dispatch;

import dev.mvlcak.useractivity.command.Command;
import dev.mvlcak.useractivity.handler.CommandHandler;

public class CommandDispatcher implements AutoCloseable {

    private final CommandHandler commandHandler;

    public CommandDispatcher(CommandHandler commandHandler) {
        this.commandHandler = commandHandler;
    }

    public void submit(Command command) {
        commandHandler.handle(command);
    }

    @Override
    public void close() {

    }
}
