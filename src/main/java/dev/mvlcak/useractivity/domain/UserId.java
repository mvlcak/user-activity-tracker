package dev.mvlcak.useractivity.domain;

import dev.mvlcak.useractivity.command.InvalidCommandException;

import java.util.regex.Pattern;

public record UserId(String id) {
    private static final Pattern USER_ID = Pattern.compile("[A-Za-z0-9_-]+");

    public UserId {
        if (!USER_ID.matcher(id).matches()) {
            throw new InvalidCommandException("Invalid user_id: '" + id + "'");
        }
    }
}
