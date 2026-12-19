package dev.mvlcak.useractivity.repository.impl;

import org.h2.jdbcx.JdbcConnectionPool;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SchemaInitializerTest {

    private JdbcConnectionPool dataSource;

    @BeforeEach
    void setUp() {
        dataSource = JdbcConnectionPool.create("jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
    }

    @AfterEach
    void tearDown() {
        dataSource.dispose();
    }

    @Test
    void isIdempotent() throws SQLException {
        SchemaInitializer.init(dataSource);
        SchemaInitializer.init(dataSource);

        assertEquals(Set.of("USERS", "DATA_MODIFICATIONS"), tableNames());
    }

    private Set<String> tableNames() throws SQLException {
        Set<String> names = new HashSet<>();
        try (var conn = dataSource.getConnection();
             var rs = conn.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                names.add(rs.getString("TABLE_NAME"));
            }
        }
        return names;
    }
}
