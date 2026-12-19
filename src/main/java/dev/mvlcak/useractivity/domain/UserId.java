package dev.mvlcak.useractivity.domain;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Identifier of a user: 1 to {@value #MAX_LENGTH} characters, letters, digits, {@code _} and {@code -} only.
 *
 * @param id the identifier
 * @throws IllegalArgumentException if {@code id} is too long or contains a character that is not allowed
 */
public record UserId(String id) {
    public static final int MAX_LENGTH = 64;
    private static final Pattern USER_ID = Pattern.compile("[A-Za-z0-9_-]+");

    public UserId {
        Objects.requireNonNull(id, "id cannot be null");
        if (id.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("user_id length above " + MAX_LENGTH + " characters");
        }
        if (!USER_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("Invalid user_id: '" + id + "'");
        }
    }
}
