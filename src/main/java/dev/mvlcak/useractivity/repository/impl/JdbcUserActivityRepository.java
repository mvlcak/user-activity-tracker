package dev.mvlcak.useractivity.repository.impl;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.repository.RepositoryException;
import dev.mvlcak.useractivity.repository.UserActivityRepository;

import javax.sql.DataSource;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * JDBC-backed repository. Every business rule is enforced by conditional SQL: login is an update
 * of an existing logged-out user, or else an insert of a new one; every other operation is a single statement.
 * <p>
 * Thread safety: operations on the same user are serialized by a per-user {@link ReentrantLock},
 * so e.g. a data modification can never interleave with a logout of the same user.
 * Operations on different users run in parallel. {@link #stats()} takes no lock, because it is
 * a single SELECT that reads a consistent snapshot.
 * <p>
 * The locks live in this instance, so the guarantee holds only while all writes to the database
 * go through this one repository instance in this one JVM.
 */
public class JdbcUserActivityRepository implements UserActivityRepository {

    private static final String LOGIN_EXISTING =
            "UPDATE users SET logged_in = TRUE WHERE user_id = ? AND logged_in = FALSE";
    private static final String LOGIN_NEW = """
            INSERT INTO users (user_id, logged_in)
            SELECT ?, TRUE WHERE NOT EXISTS (SELECT 1 FROM users WHERE user_id = ?)
            """;
    private static final String LOGOUT =
            "UPDATE users SET logged_in = FALSE WHERE user_id = ? AND logged_in = TRUE";
    private static final String DATA_MODIFY = """
            INSERT INTO data_modifications (user_id)
            SELECT user_id FROM users WHERE user_id = ? AND logged_in = TRUE
            """;
    private static final String COUNT_LOGGED_IN_WITH_MODIFICATIONS = """
            SELECT u.user_id, u.logged_in, COUNT(m.id)
            FROM users u LEFT JOIN data_modifications m ON m.user_id = u.user_id
            GROUP BY u.user_id, u.logged_in ORDER BY u.user_id
            """;

    private final DataSource dataSource;
    // One lock per user ever seen; never evicted, which is fine for a short-lived console session.
    private final ConcurrentMap<UserId, Lock> userLocks = new ConcurrentHashMap<>();

    public JdbcUserActivityRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public boolean login(UserId userId) {
        return withUserLock(userId, () ->
                updateOrThrow("login", userId, LOGIN_EXISTING, userId.id()) > 0
                        // LOGIN_NEW uses the id twice: the inserted value and the NOT EXISTS check
                        || updateOrThrow("login", userId, LOGIN_NEW, userId.id(), userId.id()) > 0);
    }

    @Override
    public boolean logout(UserId userId) {
        return withUserLock(userId, () -> updateOrThrow("logout", userId, LOGOUT, userId.id()) > 0);
    }

    @Override
    public boolean dataModify(UserId userId) {
        return withUserLock(userId, () -> updateOrThrow("data modification", userId, DATA_MODIFY, userId.id()) > 0);
    }

    @Override
    public Stats stats() {
        try (var conn = dataSource.getConnection();
             var st = conn.createStatement();
             ResultSet rs = st.executeQuery(COUNT_LOGGED_IN_WITH_MODIFICATIONS)) {
            long loggedIn = 0;
            Map<UserId, Long> modifications = new LinkedHashMap<>();
            while (rs.next()) {
                if (rs.getBoolean(2)) {
                    loggedIn++;
                }
                modifications.put(new UserId(rs.getString(1)), rs.getLong(3));
            }
            return new Stats(loggedIn, Collections.unmodifiableMap(modifications));
        } catch (SQLException e) {
            throw new RepositoryException("Failed to load stats", e);
        }
    }

    private <T> T withUserLock(UserId userId, Supplier<T> action) {
        Lock lock = userLocks.computeIfAbsent(userId, id -> new ReentrantLock());
        lock.lock();
        try {
            return action.get();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Runs an update and wraps any {@link SQLException} in a {@link RepositoryException}.
     *
     * @param operation  name of the operation, for the error message
     * @param userId     the user the operation is for, for the error message
     * @param sql        the statement to run
     * @param parameters values bound to the statement's {@code ?} placeholders, in order
     * @return the number of affected rows
     */
    private int updateOrThrow(String operation, UserId userId, String sql, String... parameters) {
        try {
            return executeUpdate(sql, parameters);
        } catch (SQLException e) {
            throw new RepositoryException("Failed " + operation + " for user " + userId.id(), e);
        }
    }

    private int executeUpdate(String sql, String... parameters) throws SQLException {
        try (var conn = dataSource.getConnection(); var ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < parameters.length; i++) {
                ps.setString(i + 1, parameters[i]);
            }
            return ps.executeUpdate();
        }
    }
}
