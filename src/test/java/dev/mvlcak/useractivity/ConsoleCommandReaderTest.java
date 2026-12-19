package dev.mvlcak.useractivity;

import dev.mvlcak.useractivity.command.Command;
import dev.mvlcak.useractivity.command.CommandParser;
import dev.mvlcak.useractivity.dispatch.CommandDispatcher;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.handler.RecordingCommandHandler;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ConsoleCommandReaderTest {

    private static final UserId ALICE = new UserId("alice");

    @Test
    void submitsValidCommandsInOrder() throws IOException {
        var handled = run("""
                LOGIN(alice)
                DATA_MODIFY(alice)
                STATS()
                LOGOUT(alice)
                """);

        assertEquals(List.of(
                new Command.Login(ALICE),
                new Command.DataModify(ALICE),
                new Command.Stats(),
                new Command.Logout(ALICE)), handled);
    }

    @Test
    void skipsInvalidAndBlankLinesAndKeepsReading() throws IOException {
        var handled = run("""
                login(alice)
                
                FOO(alice)
                LOGIN(al!ce)
                   \t
                LOGIN()
                STATS(alice)
                LOGIN(alice)
                """);

        assertEquals(List.of(new Command.Login(ALICE)), handled);
    }

    @Test
    void acceptsLeadingAndTrailingWhitespace() throws IOException {
        var handled = run("  \tLOGIN(alice)  \n");

        assertEquals(List.of(new Command.Login(ALICE)), handled);
    }

    @Test
    void stopsReadingAtExit() throws IOException {
        var handled = run("""
                LOGIN(alice)
                EXIT()
                DATA_MODIFY(alice)
                STATS()
                """);

        assertEquals(List.of(new Command.Login(ALICE)), handled);
    }

    /**
     * Runs the reader over {@code input} and returns the handled commands. Closing the dispatcher waits until
     * every submitted command has been handled, so the result is complete.
     */
    private static List<Command> run(String input) throws IOException {
        var handler = new RecordingCommandHandler();
        try (var dispatcher = new CommandDispatcher(handler, 1)) {
            new ConsoleCommandReader(new BufferedReader(new StringReader(input)), new CommandParser(), dispatcher).run();
        }
        return handler.handled();
    }
}
