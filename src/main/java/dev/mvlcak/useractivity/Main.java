package dev.mvlcak.useractivity;

import dev.mvlcak.useractivity.command.CommandParser;
import dev.mvlcak.useractivity.dispatch.CommandDispatcher;
import dev.mvlcak.useractivity.handler.CommandHandler;
import dev.mvlcak.useractivity.repository.impl.UserActivityRepositoryImpl;
import dev.mvlcak.useractivity.service.UserActivityService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Main {

    private static final Logger log = Logger.getLogger(Main.class.getName());

    static void main() {
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var commandHandler = new CommandHandler(new UserActivityService(new UserActivityRepositoryImpl(), System.out));

        try (var dispatcher = new CommandDispatcher(commandHandler)) {
            new ConsoleCommandReader(in, new CommandParser(), dispatcher).run();
        } catch (IOException e) {
            log.log(Level.SEVERE, "Failed to read from STDIN, shutting down", e);
            System.exit(1);
        }
    }
}
