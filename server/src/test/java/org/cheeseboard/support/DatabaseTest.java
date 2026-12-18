package org.cheeseboard.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Tests that need a database extend this class. It starts a real, throw-away
 * PostgreSQL once and points Spring at it. Every test starts with empty tables.
 */
public abstract class DatabaseTest {

    private static final EmbeddedPostgres POSTGRES = start();
    private static final Path ASSETS = tempFolder();

    private static Path tempFolder() {
        try {
            return Files.createTempDirectory("cheeseboard-assets");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static EmbeddedPostgres start() {
        try {
            return EmbeddedPostgres.start();
        } catch (IOException e) {
            throw new IllegalStateException("could not start the test database", e);
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> POSTGRES.getJdbcUrl("postgres", "postgres"));
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> "postgres");
        registry.add("cheeseboard.assets-dir", () -> ASSETS.toString());
    }

    @Autowired
    protected JdbcTemplate jdbc;

    @BeforeEach
    void emptyTables() {
        jdbc.execute("TRUNCATE users, campaigns, memberships, chat_messages, assets, scenes, tokens RESTART IDENTITY CASCADE");
    }
}
