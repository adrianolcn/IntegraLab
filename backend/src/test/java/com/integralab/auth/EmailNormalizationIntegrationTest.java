package com.integralab.auth;

import com.integralab.ApiIntegrationSupport;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import javax.sql.DataSource;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "jwt.secret=integration-test-secret-with-at-least-thirty-two-bytes", "app.mail.enabled=true",
    "app.mail.from=accounts@example.test", "app.security.rate-limit-enabled=false"
})
class EmailNormalizationIntegrationTest extends ApiIntegrationSupport {
    private static final String PASSWORD = "TestPassword123!";
    @MockitoBean JavaMailSender mail;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;

    private String loginEmail(String email) throws Exception {
        return postJson("/api/auth/login", null, Map.of("email", email, "password", PASSWORD)).path("user").path("email").asText();
    }

    @Test void registrationLoginAndRecoveryIgnoreLetterCase() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        String typed = "Aluno." + email.toUpperCase(Locale.ROOT);
        String stored = "aluno." + email;
        var account = postJson("/api/auth/register", null, Map.of("name", "Student", "email", typed, "password", PASSWORD));
        UUID id = UUID.fromString(account.path("user").path("id").asText());
        try {
            assertEquals(stored, account.path("user").path("email").asText());
            assertEquals(stored, getJson("/api/me", "Bearer " + account.path("token").asText()).path("email").asText());
            for (String variant : List.of(typed, stored, stored.toUpperCase(Locale.ROOT))) {
                assertEquals(stored, loginEmail(variant));
                mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("name", "Other", "email", variant, "password", PASSWORD))))
                        .andExpect(status().isBadRequest());
            }
            postJson("/api/auth/forgot-password", null, Map.of("email", typed));
            verify(mail, timeout(5000)).send(argThat((SimpleMailMessage message) -> List.of(message.getTo()).contains(stored)));
        } finally {
            users.deleteById(id);
        }
    }

    @Test void olderAccountsThatDifferOnlyByCaseStayReachable() throws Exception {
        var lower = student();
        String mixed = lower.email().replace("@example", "@Example");
        UUID mixedId = UUID.randomUUID();
        jdbc.update("insert into users(id, name, email, password_hash) select ?, 'Older', ?, password_hash from users where id = ?",
                mixedId, mixed, lower.id());
        try {
            assertEquals(mixed, loginEmail(mixed));
            assertEquals(lower.email(), loginEmail(lower.email()));
            assertEquals(lower.email(), loginEmail(lower.email().toUpperCase(Locale.ROOT)));
        } finally {
            users.deleteById(mixedId);
        }
    }

    @Test void migrationConvertsOnlyAccountsWithoutConflicts() {
        String schema = "email_migration_" + UUID.randomUUID().toString().replace("-", "");
        try {
            flyway(schema, "28").migrate();
            for (String email : List.of("Single@Example.test", "plain@example.test", "Ana@example.test", "ana@example.test", "BIA@example.test", "Bia@example.test")) {
                jdbc.update("insert into " + schema + ".users(name, email, password_hash) values ('Student', ?, 'hash')", email);
            }
            var before = jdbc.queryForList("select id from " + schema + ".users order by id", UUID.class);
            flyway(schema, "29").migrate();
            assertEquals(before, jdbc.queryForList("select id from " + schema + ".users order by id", UUID.class));
            assertEquals(Set.of("single@example.test", "plain@example.test", "Ana@example.test", "ana@example.test", "BIA@example.test", "Bia@example.test"),
                    new HashSet<>(jdbc.queryForList("select email from " + schema + ".users", String.class)));
        } finally {
            jdbc.execute("drop schema if exists " + schema + " cascade");
        }
    }

    private Flyway flyway(String schema, String target) {
        return Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target(target).load();
    }
}
