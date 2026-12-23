package com.integralab.auth;

import com.integralab.ApiIntegrationSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.MediaType;
import org.mockito.ArgumentCaptor;
import java.time.Duration;
import java.util.Map;
import java.util.function.BooleanSupplier;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "jwt.secret=integration-test-secret-with-at-least-thirty-two-bytes", "app.mail.enabled=true",
    "app.mail.from=accounts@example.test", "app.frontend-url=http://localhost:5173", "app.security.rate-limit-enabled=false"
})
@ExtendWith(OutputCaptureExtension.class)
class AccountSecurityIntegrationTest extends ApiIntegrationSupport {
    @MockitoBean JavaMailSender mail;
    @Autowired JdbcTemplate jdbc;

    private static void await(BooleanSupplier condition) {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> { while (!condition.getAsBoolean()) Thread.sleep(20); });
    }
    private int storedTokens(Student student) {
        return jdbc.queryForObject("select count(*) from account_tokens where user_id = ?", Integer.class, student.id());
    }
    /** The email leaves in the background, so wait until its token is committed. */
    private tools.jackson.databind.JsonNode requestReset(Student student) throws Exception {
        var response = postJson("/api/auth/forgot-password", null, Map.of("email", student.email()));
        await(() -> storedTokens(student) == 1);
        return response;
    }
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
        requestReset(student);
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
        var known = requestReset(student);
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
    @Test void failedResetEmailKeepsTheResponseAndIsLoggedWithoutPersonalData(CapturedOutput output) throws Exception {
        var student = student();
        doThrow(new MailSendException("SMTP detail for " + student.email())).when(mail).send(any(SimpleMailMessage.class));
        var known = postJson("/api/auth/forgot-password", null, Map.of("email", student.email()));
        assertEquals(postJson("/api/auth/forgot-password", null, Map.of("email", "unknown@example.test")), known);
        await(() -> output.getAll().contains("Password reset request failed requestId="));
        assertTrue(output.getAll().contains("type=MailSendException"));
        assertFalse(output.getAll().contains(student.email()));
        assertEquals(0, storedTokens(student));
    }
    @Test void resetResponseDoesNotWaitForTheEmail() throws Exception {
        var student = student();
        var release = new java.util.concurrent.CountDownLatch(1);
        doAnswer(call -> release.await(10, java.util.concurrent.TimeUnit.SECONDS)).when(mail).send(any(SimpleMailMessage.class));
        postJson("/api/auth/forgot-password", null, Map.of("email", student.email()));
        verify(mail, timeout(5000)).send(any(SimpleMailMessage.class));
        assertEquals(0, storedTokens(student));
        release.countDown();
        await(() -> storedTokens(student) == 1);
    }
    @Test void failedVerificationEmailIsReportedAndLeavesNoToken() throws Exception {
        var student = student();
        doThrow(new MailSendException("SMTP detail must not leak")).when(mail).send(any(SimpleMailMessage.class));
        mvc.perform(post("/api/account/request-verification").header("Authorization", student.authorization()))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.code").value("EMAIL_UNAVAILABLE"));
        assertEquals(0, storedTokens(student));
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
