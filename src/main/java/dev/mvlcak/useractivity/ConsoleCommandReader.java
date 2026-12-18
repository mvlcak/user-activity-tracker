package dev.mvlcak.useractivity;

import dev.mvlcak.useractivity.command.Command;
import dev.mvlcak.useractivity.command.CommandParser;
import dev.mvlcak.useractivity.command.InvalidCommandException;
import dev.mvlcak.useractivity.dispatch.CommandDispatcher;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.logging.Logger;

public class ConsoleCommandReader {

    private final BufferedReader in;
    private final CommandParser parser;
    private final CommandDispatcher dispatcher;

    private static final Logger log = Logger.getLogger(ConsoleCommandReader.class.getName());

    public ConsoleCommandReader(BufferedReader in, CommandParser parser, CommandDispatcher dispatcher) {
        this.in = in;
        this.parser = parser;
        this.dispatcher = dispatcher;
    }

    public void run() throws IOException {
        String line;
        while ((line = in.readLine()) != null) {          // null = EOF (Ctrl+D / piped file ended)
            if (line.isBlank()) {
                continue;
            }
            try {
                Command command = parser.parse(line.trim());
                if (command instanceof Command.Exit) {
                    break;                                 // stop reading; shutdown happens in close()
                }
                dispatcher.submit(command);                // returns immediately
            } catch (InvalidCommandException e) {
                log.info("Invalid command: " + e.getMessage());
            }
        }
    }
}
