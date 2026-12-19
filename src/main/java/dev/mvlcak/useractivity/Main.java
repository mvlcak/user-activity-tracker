package dev.mvlcak.useractivity;

import dev.mvlcak.useractivity.command.CommandParser;
import dev.mvlcak.useractivity.dispatch.CommandDispatcher;
import dev.mvlcak.useractivity.handler.CommandHandler;
import dev.mvlcak.useractivity.repository.impl.JdbcUserActivityRepository;
import dev.mvlcak.useractivity.repository.impl.SchemaInitializer;
import dev.mvlcak.useractivity.service.UserActivityService;
import org.h2.jdbcx.JdbcConnectionPool;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.LogManager;
import java.util.logging.Logger;

public class Main {

    private static final String LOGGING_CONFIG = "/logging.properties";
    private static final String LOGGING_CONFIG_PROPERTY = "java.util.logging.config.file";

    static {
        configureLogging();
    }

    private static final Logger log = Logger.getLogger(Main.class.getName());
    private static final String DB_URL = "jdbc:h2:mem:user-activity;DB_CLOSE_DELAY=-1";

    /**
     * Number of threads processing commands. The connection pool has the same size, so a worker never
     * waits for a connection. The command dispatcher uses the same number of lanes.
     */
    private static final int WORKER_THREADS = Runtime.getRuntime().availableProcessors();

    static void main() {
        int exitCode = 0;
        var in = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
        var dataSource = JdbcConnectionPool.create(DB_URL, "sa", "");
        dataSource.setMaxConnections(WORKER_THREADS);
        try {
            SchemaInitializer.init(dataSource);
            var repository = new JdbcUserActivityRepository(dataSource);
            var commandHandler = new CommandHandler(new UserActivityService(repository, System.out));

            try (var dispatcher = new CommandDispatcher(commandHandler, WORKER_THREADS)) {
                new ConsoleCommandReader(in, new CommandParser(), dispatcher).run();
            } catch (IOException e) {
                log.log(Level.SEVERE, "Failed to read from STDIN, shutting down", e);
                exitCode = 1;
            }
        } finally {
            dataSource.dispose();
        }
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    /**
     * Loads {@code logging.properties} from the classpath, unless a config file was given with
     * {@code -Djava.util.logging.config.file}. Failing to load it is not fatal: JDK defaults are kept.
     */
    private static void configureLogging() {
        if (System.getProperty(LOGGING_CONFIG_PROPERTY) != null) {
            return;
        }
        try (InputStream config = Main.class.getResourceAsStream(LOGGING_CONFIG)) {
            if (config != null) {
                LogManager.getLogManager().readConfiguration(config);
            }
        } catch (IOException e) {
            System.err.println("Could not load " + LOGGING_CONFIG + ", using default logging: " + e.getMessage());
        }
    }
}
