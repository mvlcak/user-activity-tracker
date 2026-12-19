package dev.mvlcak.useractivity.command;

import dev.mvlcak.useractivity.domain.UserId;

/**
 * Sealed interface for Application Commands
 */
public sealed interface Command {

    /**
     * Sealed interface for Commands with userId
     */
    sealed interface UserCommand extends Command {
        UserId userId();
    }

    /**
     * Logs in a user.
     * A user who is already logged in cannot log in again.
     *
     * @param userId the user to log in
     */
    record Login(UserId userId) implements UserCommand {
        public static final String NAME = "LOGIN";
    }

    /**
     * Logs out a user.
     * A user who is not logged in cannot be logged out.
     *
     * @param userId the user to log out
     */
    record Logout(UserId userId) implements UserCommand {
        public static final String NAME = "LOGOUT";
    }


    /**
     * Indicates that a logged-in user is modifying data.
     * If the user is not logged in, the command should be ignored.
     * Multiple commands with the same user_id must result to multiple modification entries
     *
     * @param userId the logged-in user modifying data
     */
    record DataModify(UserId userId) implements UserCommand {
        public static final String NAME = "DATA_MODIFY";
    }

    /**
     * Prints application statistics:
     * - Number of currently logged-in users
     * - Number of data modifications per user
     */
    record Stats() implements Command {
        public static final String NAME = "STATS";
    }

    /**
     * Gracefully terminates the application
     */
    record Exit() implements Command {
        public static final String NAME = "EXIT";
    }
}
