package dev.mvlcak.useractivity.repository.impl;

import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;
import org.h2.jdbcx.JdbcConnectionPool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;

class JdbcUserActivityRepositoryTest {

    private static final UserId ALICE = new UserId("alice");
    private static final UserId BOB = new UserId("bob");

    private JdbcConnectionPool dataSource;
    private JdbcUserActivityRepository repository;

    @BeforeEach
    void setUp() {
        dataSource = JdbcConnectionPool.create("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        SchemaInitializer.init(dataSource);
        repository = new JdbcUserActivityRepository(dataSource);
    }

    @AfterEach
    void tearDown() {
        dataSource.dispose();
    }

    @Test
    void loginTwiceKeepsSingleLoggedInUser() {
        assertTrue(repository.login(ALICE));
        assertFalse(repository.login(ALICE));

        assertEquals(new Stats(1L, Map.of(ALICE, 0L)), repository.stats());
    }

    @Test
    void concurrentFirstLoginOfSameUserSucceedsExactlyOnce() throws Exception {
        int threads = 16;
        int rounds = 200;
        for (int round = 0; round < rounds; round++) {
            var user = new UserId("user-" + round);
            var start = new CountDownLatch(1);
            try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
                List<Future<Boolean>> futures = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    futures.add(executor.submit(() -> {
                        start.await();
                        return repository.login(user);
                    }));
                }
                start.countDown();
                int successes = 0;
                for (var future : futures) {
                    if (future.get()) {
                        successes++;
                    }
                }
                assertEquals(1, successes, "successful logins of " + user.id());
            }
        }

        assertEquals(rounds, repository.stats().loggedInUsers());
    }

    @Test
    void logoutOfUnknownUserIsIgnored() {
        assertFalse(repository.logout(ALICE));

        assertEquals(new Stats(0L, Map.of()), repository.stats());
    }

    @Test
    void loginAfterLogoutWorks() {
        assertTrue(repository.login(ALICE));
        assertTrue(repository.logout(ALICE));
        assertTrue(repository.login(ALICE));

        assertEquals(1L, (long) repository.stats().loggedInUsers());
    }

    @Test
    void logoutTwiceSucceedsOnlyOnce() {
        repository.login(ALICE);

        assertTrue(repository.logout(ALICE));
        assertFalse(repository.logout(ALICE));
        assertEquals(new Stats(0L, Map.of(ALICE, 0L)), repository.stats());
    }

    @Test
    void dataModifyCountsEachEntryForLoggedInUser() {
        repository.login(ALICE);

        assertTrue(repository.dataModify(ALICE));
        assertTrue(repository.dataModify(ALICE));

        assertEquals(Map.of(ALICE, 2L), repository.stats().dataModifications());
    }

    @Test
    void dataModifyIsIgnoredWhenNotLoggedIn() {
        assertFalse(repository.dataModify(ALICE));

        repository.login(BOB);
        repository.logout(BOB);
        assertFalse(repository.dataModify(BOB));

        assertEquals(new Stats(0L, Map.of(BOB, 0L)), repository.stats());
    }
}
