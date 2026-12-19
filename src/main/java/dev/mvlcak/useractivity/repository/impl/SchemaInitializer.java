package dev.mvlcak.useractivity.repository.impl;

import dev.mvlcak.useractivity.repository.RepositoryException;

import javax.sql.DataSource;
import java.sql.SQLException;

/**
 * Creates the database schema from {@code schema.sql} on the classpath. The script is idempotent
 * ({@code IF NOT EXISTS}), so running the initializer more than once is safe.
 */
public final class SchemaInitializer {

    private static final String SCHEMA_SCRIPT = "schema.sql";

    private SchemaInitializer() {
    }

    public static void init(DataSource dataSource) {
        try (var conn = dataSource.getConnection(); var st = conn.createStatement()) {
            st.execute("RUNSCRIPT FROM 'classpath:" + SCHEMA_SCRIPT + "'");
        } catch (SQLException e) {
            throw new RepositoryException("Failed to initialize database schema", e);
        }
    }
}
