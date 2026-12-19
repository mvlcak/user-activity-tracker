package dev.mvlcak.useractivity.command;

import dev.mvlcak.useractivity.domain.UserId;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CommandParser {

    private static final Pattern SYNTAX =
            Pattern.compile("([A-Z_]+)\\s*+\\(\\s*+([^()\\s]*+)\\s*+\\)");

    public Command parse(String line) {
        if (line == null) {
            throw new InvalidCommandException("Empty input");
        }
        Matcher m = SYNTAX.matcher(line);
        if (!m.matches()) {
            throw new InvalidCommandException("Malformed command: '" + line + "'");
        }
        String name = m.group(1);
        String arg = m.group(2);

        return switch (name) {
            case Command.Login.NAME -> new Command.Login(requireUserId(name, arg));
            case Command.Logout.NAME -> new Command.Logout(requireUserId(name, arg));
            case Command.DataModify.NAME -> new Command.DataModify(requireUserId(name, arg));
            case Command.Stats.NAME -> {
                requireNoArg(name, arg);
                yield new Command.Stats();
            }
            case Command.Exit.NAME -> {
                requireNoArg(name, arg);
                yield new Command.Exit();
            }
            default -> throw new InvalidCommandException("Unknown command: " + name);
        };
    }

    private static UserId requireUserId(String name, String arg) {
        if (arg.isEmpty()) {
            throw new InvalidCommandException(name + " requires a user_id");
        }
        try {
            return new UserId(arg);
        } catch (IllegalArgumentException e) {
            throw new InvalidCommandException(e.getMessage());
        }
    }

    private static void requireNoArg(String name, String arg) {
        if (!arg.isEmpty()) {
            throw new InvalidCommandException(name + " takes no arguments");
        }
    }
}
