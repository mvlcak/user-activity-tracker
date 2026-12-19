package dev.mvlcak.useractivity.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserIdTest {

    @Test
    void acceptsValidId() {
        assertDoesNotThrow(() -> new UserId("Alice_01-x"));
        assertDoesNotThrow(() -> new UserId("a".repeat(UserId.MAX_LENGTH)));
    }

    @Test
    void rejectsInvalidIdWithIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new UserId(""));
        assertThrows(IllegalArgumentException.class, () -> new UserId("al!ce"));
        String name = "a".repeat(UserId.MAX_LENGTH + 1);
        assertThrows(IllegalArgumentException.class, () -> new UserId(name));
    }

    @Test
    void rejectsNull() {
        assertThrows(NullPointerException.class, () -> new UserId(null));
    }
}
