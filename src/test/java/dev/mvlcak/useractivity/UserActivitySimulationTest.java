package dev.mvlcak.useractivity;

import dev.mvlcak.useractivity.command.Command;
import dev.mvlcak.useractivity.command.CommandParser;
import dev.mvlcak.useractivity.dispatch.CommandDispatcher;
import dev.mvlcak.useractivity.domain.Stats;
import dev.mvlcak.useractivity.domain.UserId;
import dev.mvlcak.useractivity.handler.CommandHandler;
import dev.mvlcak.useractivity.repository.impl.JdbcUserActivityRepository;
import dev.mvlcak.useractivity.repository.impl.SchemaInitializer;
import dev.mvlcak.useractivity.service.UserActivityService;
import org.h2.jdbcx.JdbcConnectionPool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * End-to-end tests over the real stack: dispatcher, handler, service, JDBC repository and an in-memory H2 database.
 */
class UserActivitySimulationTest {

    private static final int LANES = 4;
    private static final String NL = System.lineSeparator();
    private JdbcConnectionPool dataSource;
    private JdbcUserActivityRepository repository;
    private ByteArrayOutputStream output;
    private CommandHandler handler;

    @BeforeEach
    void setUp() {
        dataSource = JdbcConnectionPool.create("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        dataSource.setMaxConnections(LANES);
        SchemaInitializer.init(dataSource);
        repository = new JdbcUserActivityRepository(dataSource);
        output = new ByteArrayOutputStream();
        handler = new CommandHandler(
                new UserActivityService(repository, new PrintStream(output, true, StandardCharsets.UTF_8)));
    }

    @AfterEach
    void tearDown() {
        dataSource.dispose();
    }

    /**
     * Simulates many users working at the same time: each user is a thread submitting its own session.
     * Every user logs in twice (the second is ignored) and modifies data; odd users then log out and try to
     * modify data again (ignored) and log out again (ignored).
     */
    @Test
    void concurrentUsersProduceConsistentStatistics() throws Exception {
        int users = 100;
        int modificationsPerUser = 25;
        var start = new CountDownLatch(1);

        try (var dispatcher = new CommandDispatcher(handler, LANES);
             var simulatedUsers = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> sessions = new ArrayList<>();
            for (int u = 0; u < users; u++) {
                var user = new UserId("user-" + u);
                boolean logsOut = u % 2 == 1;
                sessions.add(simulatedUsers.submit(() -> {
                    start.await();
                    dispatcher.submit(new Command.Login(user));
                    dispatcher.submit(new Command.Login(user));
                    for (int i = 0; i < modificationsPerUser; i++) {
                        dispatcher.submit(new Command.DataModify(user));
                    }
                    if (logsOut) {
                        dispatcher.submit(new Command.Logout(user));
                        dispatcher.submit(new Command.DataModify(user));
                        dispatcher.submit(new Command.Logout(user));
                    }
                    return null;
                }));
            }
            start.countDown();
            for (var session : sessions) {
                session.get();               // rethrows if a simulated user failed
            }
        }                                    // dispatcher.close() waits for every submitted command

        Map<UserId, Long> expectedModifications = new HashMap<>();
        for (int u = 0; u < users; u++) {
            expectedModifications.put(new UserId("user-" + u), (long) modificationsPerUser);
        }
        assertEquals(new Stats(users / 2, expectedModifications), repository.stats());
    }

    @Test
    void readmeExampleProducesExpectedOutput() throws IOException {
        var input = """
                LOGIN(alice)
                LOGIN(alice)
                DATA_MODIFY(alice)
                DATA_MODIFY(alice)
                DATA_MODIFY(bob)
                STATS()
                LOGOUT(alice)
                STATS()
                EXIT()
                LOGIN(bob)
                """;

        try (var dispatcher = new CommandDispatcher(handler, LANES)) {
            new ConsoleCommandReader(new BufferedReader(new StringReader(input)), new CommandParser(), dispatcher).run();
        }

        assertEquals("User logged in: alice" + NL
                + "Data modified by logged in user: alice" + NL
                + "Data modified by logged in user: alice" + NL
                + "Logged-in users: 1" + NL
                + "Data modifications per user:" + NL
                + "  alice: 2" + NL
                + "User logged out: alice" + NL
                + "Logged-in users: 0" + NL
                + "Data modifications per user:" + NL
                + "  alice: 2" + NL, output.toString(StandardCharsets.UTF_8));
    }
}
