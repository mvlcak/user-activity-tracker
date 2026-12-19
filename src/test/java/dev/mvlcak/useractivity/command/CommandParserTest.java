package dev.mvlcak.useractivity.command;

import dev.mvlcak.useractivity.domain.UserId;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommandParserTest {

    private static final UserId ALICE = new UserId("alice");

    private final CommandParser parser = new CommandParser();

    @Test
    void parsesLogin() {
        assertEquals(new Command.Login(ALICE), parser.parse("LOGIN(alice)"));
    }

    @Test
    void parsesLogout() {
        assertEquals(new Command.Logout(ALICE), parser.parse("LOGOUT(alice)"));
    }

    @Test
    void parsesDataModify() {
        assertEquals(new Command.DataModify(ALICE), parser.parse("DATA_MODIFY(alice)"));
    }

    @Test
    void parsesStats() {
        assertEquals(new Command.Stats(), parser.parse("STATS()"));
    }

    @Test
    void parsesExit() {
        assertEquals(new Command.Exit(), parser.parse("EXIT()"));
    }

    @Test
    void allowsWhitespaceAroundNameParenthesesAndArgument() {
        assertEquals(new Command.Login(ALICE), parser.parse("LOGIN ( alice )"));
        assertEquals(new Command.Stats(), parser.parse("STATS( )"));
    }

    @Test
    void acceptsAllAllowedUserIdCharacters() {
        assertEquals(new Command.Login(new UserId("Al_ice-42")), parser.parse("LOGIN(Al_ice-42)"));
    }

    @Test
    void acceptsUserIdOfMaximumLength() {
        String id = "a".repeat(UserId.MAX_LENGTH);
        assertEquals(new Command.Login(new UserId(id)), parser.parse("LOGIN(" + id + ")"));
    }

    @Test
    void rejectsLowerCaseCommandName() {
        assertInvalid("login(alice)", "Malformed command");
    }

    @Test
    void rejectsUnknownCommand() {
        assertInvalid("FOO(alice)", "Unknown command");
    }

    @Test
    void rejectsMissingUserId() {
        assertInvalid("LOGIN()", "requires a user_id");
        assertInvalid("LOGOUT()", "requires a user_id");
        assertInvalid("DATA_MODIFY()", "requires a user_id");
    }

    @Test
    void rejectsMoreThanOneArgument() {
        assertInvalid("LOGIN(alice bob)", "Malformed command");
    }

    @Test
    void rejectsInvalidUserIdCharacters() {
        assertInvalid("LOGIN(al!ce)", "Invalid user_id");
    }

    @Test
    void rejectsTooLongUserId() {
        assertInvalid("LOGIN(" + "a".repeat(UserId.MAX_LENGTH + 1) + ")", "length");
    }

    @Test
    void rejectsArgumentForCommandsWithoutArguments() {
        assertInvalid("STATS(alice)", "takes no arguments");
        assertInvalid("EXIT(alice)", "takes no arguments");
    }

    @Test
    void rejectsMissingParentheses() {
        assertInvalid("LOGIN alice", "Malformed command");
        assertInvalid("STATS", "Malformed command");
        assertInvalid("LOGIN(alice", "Malformed command");
    }

    @Test
    void rejectsTrailingGarbage() {
        assertInvalid("LOGIN(alice) extra", "Malformed command");
    }

    @Test
    void rejectsNullAndBlankInput() {
        assertInvalid(null, "Empty input");
        assertInvalid("", "Malformed command");
        assertInvalid("   ", "Malformed command");
    }

    private void assertInvalid(String line, String expectedMessagePart) {
        var e = assertThrows(InvalidCommandException.class, () -> parser.parse(line));
        assertTrue(e.getMessage().contains(expectedMessagePart),
                "message '" + e.getMessage() + "' should contain '" + expectedMessagePart + "'");
    }
}
