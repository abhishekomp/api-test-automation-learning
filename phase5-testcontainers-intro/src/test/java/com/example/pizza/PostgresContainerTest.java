package com.example.pizza;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Your first Testcontainers test.
 *
 * @Testcontainers (class) + @Container (field) tell Testcontainers to:
 *   - START the Postgres container BEFORE the tests,
 *   - STOP and DELETE it AFTER the tests.
 *
 * Because the field is `static`, the container is shared by all tests in this class
 * (started once). A non-static @Container would start a fresh container per test.
 *
 * REQUIRES DOCKER running. The first run downloads the postgres image (slow once, then cached).
 */
@Testcontainers
class PostgresContainerTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
        new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("pizzashop")
            .withUsername("test")
            .withPassword("test");

    @Test
    void containerStartsAndReportsItsConnectionDetails() {
        // Testcontainers picks a RANDOM host port and maps it to Postgres's 5432.
        assertTrue(POSTGRES.isRunning());
        System.out.println("JDBC URL  = " + POSTGRES.getJdbcUrl());   // jdbc:postgresql://localhost:<randomPort>/pizzashop
        System.out.println("Mapped port = " + POSTGRES.getMappedPort(5432));
    }

    @Test
    void canConnectAndRunAQuery() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement stmt = conn.createStatement()) {

            // Create a table, insert a row, read it back - against a REAL Postgres.
            stmt.execute("CREATE TABLE pizza (id SERIAL PRIMARY KEY, name TEXT NOT NULL)");
            stmt.execute("INSERT INTO pizza (name) VALUES ('Margherita')");

            try (ResultSet rs = stmt.executeQuery("SELECT name FROM pizza WHERE id = 1")) {
                assertTrue(rs.next());
                assertEquals("Margherita", rs.getString("name"));
            }
        }
    }
}

