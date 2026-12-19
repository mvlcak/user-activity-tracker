package dev.mvlcak.useractivity.repository;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;

/**
 * Stores user logins and data modifications.
 * <p>
 * Implementations must be thread-safe: every method is atomic, so concurrent calls for the
 * same user behave as if they ran one after another.
 */
public interface UserActivityRepository {

    /**
     * @return {@code true} if the user was logged in, {@code false} if they already were
     */
    boolean login(UserId userId);

    /**
     * @return {@code true} if the user was logged out, {@code false} if they were not logged in
     */
    boolean logout(UserId userId);

    /**
     * @return {@code true} if the modification was recorded, {@code false} if the user is not logged in
     */
    boolean dataModify(UserId userId);

    /**
     * @return a snapshot of the number of currently logged-in users and the number of data
     * modifications of every known user ({@code 0} for users without modifications)
     */
    Stats stats();
}
