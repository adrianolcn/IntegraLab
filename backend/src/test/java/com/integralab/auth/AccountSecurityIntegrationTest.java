package com.integralab.auth;

import com.integralab.ApiIntegrationSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.MediaType;
import org.mockito.ArgumentCaptor;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "jwt.secret=integration-test-secret-with-at-least-thirty-two-bytes", "app.mail.enabled=true",
    "app.mail.from=accounts@example.test", "app.frontend-url=http://localhost:5173", "app.security.rate-limit-enabled=false"
})
class AccountSecurityIntegrationTest extends ApiIntegrationSupport {
    @MockitoBean JavaMailSender mail;
    @Autowired JdbcTemplate jdbc;

    private String mailedToken() {
        var capture = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail, atLeastOnce()).send(capture.capture());
        String text = capture.getValue().getText();
        assertNotNull(text);
        assertTrue(text.contains("#token="));
        var match = java.util.regex.Pattern.compile("token=([a-f0-9]{64})").matcher(text);
        assertTrue(match.find()); return match.group(1);
    }
    @Test void passwordResetIsHashedSingleUseAndRevokesExistingSessions() throws Exception {
        var student = student();
        postJson("/api/auth/forgot-password", null, Map.of("email", student.email()));
        String token = mailedToken();
        assertNotEquals(token, jdbc.queryForObject("select token_hash from account_tokens where user_id = ?", String.class, student.id()));
        postJson("/api/auth/reset-password", null, Map.of("token", token, "password", "NewPassword12345!"));
        mvc.perform(get("/api/me").header("Authorization", student.authorization())).andExpect(status().isUnauthorized());
        var signedIn = postJson("/api/auth/login", null, Map.of("email", student.email(), "password", "NewPassword12345!"));
        assertFalse(signedIn.path("token").asText().isBlank());
        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token, "password", "AnotherPassword123!"))))
                .andExpect(status().isBadRequest());
    }
    @Test void expiredAndWrongPurposeTokensAreRejectedAndUnknownEmailsHaveSameResponse() throws Exception {
        var student = student();
        var known = postJson("/api/auth/forgot-password", null, Map.of("email", student.email()));
        var unknown = postJson("/api/auth/forgot-password", null, Map.of("email", "unknown@example.test"));
        assertEquals(known, unknown);
        String token = mailedToken();
        mvc.perform(post("/api/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token)))).andExpect(status().isBadRequest());
        jdbc.update("update account_tokens set expires_at = current_timestamp - interval '1 minute' where user_id = ?", student.id());
        mvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token, "password", "NewPassword12345!"))))
                .andExpect(status().isBadRequest());
        verify(mail, times(1)).send(any(SimpleMailMessage.class));
    }
    @Test void emailVerificationIsSingleUseAndUpdatesAccount() throws Exception {
        var student = student();
        postJson("/api/account/request-verification", student.authorization(), Map.of());
        String token = mailedToken();
        postJson("/api/auth/verify-email", null, Map.of("token", token));
        assertTrue(getJson("/api/me", student.authorization()).path("emailVerified").asBoolean());
        mvc.perform(post("/api/auth/verify-email").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("token", token)))).andExpect(status().isBadRequest());
    }
    @Test void changePasswordRequiresCurrentPasswordAndLogoutRevokesToken() throws Exception {
        var student = student();
        mvc.perform(post("/api/account/password").header("Authorization", student.authorization())
                .contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"wrong\",\"password\":\"NewPassword12345!\"}"))
                .andExpect(status().isBadRequest());
        getJson("/api/me", student.authorization());
        postJson("/api/account/password", student.authorization(), Map.of("currentPassword", "TestPassword123!", "password", "NewPassword12345!"));
        mvc.perform(get("/api/me").header("Authorization", student.authorization())).andExpect(status().isUnauthorized());
        String auth = "Bearer " + postJson("/api/auth/login", null, Map.of("email", student.email(), "password", "NewPassword12345!")).path("token").asText();
        postJson("/api/auth/logout", auth, Map.of());
        mvc.perform(get("/api/me").header("Authorization", auth)).andExpect(status().isUnauthorized());
    }
    @Test void failedEmailDoesNotLeaveUsableToken() throws Exception {
        var student = student();
        doThrow(new MailSendException("SMTP detail must not leak")).when(mail).send(any(SimpleMailMessage.class));
        mvc.perform(post("/api/auth/forgot-password").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", student.email()))))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("EMAIL_UNAVAILABLE"));
        assertEquals(0, jdbc.queryForObject("select count(*) from account_tokens where user_id = ?", Integer.class, student.id()));
    }
    @Test void protectedAccountEndpointsRejectAnonymousAndInvalidTokens() throws Exception {
        for (String path : java.util.List.of("/api/me", "/api/progress/me", "/api/theory-progress/me", "/api/badges/me")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            mvc.perform(get(path).header("Authorization", "Bearer invalid")).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/logout")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/account/request-verification")).andExpect(status().isUnauthorized());
    }
}
