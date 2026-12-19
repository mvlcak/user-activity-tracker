package dev.mvlcak.useractivity.handler;

import dev.mvlcak.useractivity.command.Command;
import dev.mvlcak.useractivity.service.UserActivityService;

public class CommandHandler {
    private final UserActivityService service;

    public CommandHandler(UserActivityService service) {
        this.service = service;
    }

    public void handle(Command command) {
        switch (command) {
            case Command.Login c -> service.login(c.userId());
            case Command.Logout c -> service.logout(c.userId());
            case Command.DataModify c -> service.dataModify(c.userId());
            case Command.Stats _ -> service.stats();
            case Command.Exit _ -> throw new IllegalStateException("EXIT is handled by ConsoleCommandReader");
        }
    }

}
