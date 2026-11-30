package com.campuscarry.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Base class for integration tests that need a real database. H2 can't
 * stand in here — the app relies on native Postgres enums
 * ({@code request_status}, {@code escrow_status}, ...) and a hand-written
 * native {@code UPDATE ... WHERE status = 'OPEN'} query for concurrency-safe
 * acceptance, neither of which H2 reproduces faithfully. Each subclass gets
 * its own container (started once per test class, reused across its
 * {@code @Test} methods) with Flyway migrations applied for real.
 * <p>
 * Demo data seeding is disabled so each test starts from a clean, minimal
 * schema and builds exactly the fixtures it needs.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public abstract class AbstractIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("campuscarry_test")
            .withUsername("campuscarry_test")
            .withPassword("campuscarry_test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.flyway.enabled", () -> "true");
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add("app.seed.enabled", () -> "false");
    }
}
