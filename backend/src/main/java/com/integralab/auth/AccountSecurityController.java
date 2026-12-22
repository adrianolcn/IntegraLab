package com.integralab.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AccountSecurityController {
    private final AccountSecurityService accounts;
    private final PasswordResetRequests passwordResets;
    public AccountSecurityController(AccountSecurityService accounts, PasswordResetRequests passwordResets) {
        this.accounts = accounts; this.passwordResets = passwordResets;
    }
    public record EmailRequest(@NotBlank @Email @Size(max=255) String email) {}
    public record TokenRequest(@NotBlank @Size(max=64) String token) {}
    public record ResetRequest(@NotBlank @Size(max=64) String token, @NotBlank @Size(min=12,max=72) String password) {}
    public record ChangeRequest(@NotBlank String currentPassword, @NotBlank @Size(min=12,max=72) String password) {}
    @PostMapping("/auth/forgot-password")
    public Map<String,String> forgot(@Valid @RequestBody EmailRequest request) {
        passwordResets.submit(request.email()); return Map.of("message", "If this account exists, an email has been sent");
    }
    @PostMapping("/auth/reset-password")
    public Map<String,String> reset(@Valid @RequestBody ResetRequest request) {
        accounts.consumeToken(request.token(), "RESET", request.password()); return Map.of("message", "Password updated. Sign in again");
    }
    @PostMapping("/account/request-verification")
    public Map<String,String> requestVerification(@AuthenticationPrincipal UserDetails user) {
        accounts.requestToken(user.getUsername(), "VERIFY"); return Map.of("message", "Verification email requested");
    }
    @PostMapping("/auth/verify-email")
    public Map<String,String> verify(@Valid @RequestBody TokenRequest request) {
        accounts.consumeToken(request.token(), "VERIFY", null); return Map.of("message", "Email verified");
    }
    @PostMapping("/auth/logout")
    public Map<String,String> logout(@AuthenticationPrincipal UserDetails user) {
        accounts.logout(user.getUsername()); return Map.of("message", "All sessions revoked");
    }
    @PostMapping("/account/password")
    public Map<String,String> password(@AuthenticationPrincipal UserDetails user, @Valid @RequestBody ChangeRequest request) {
        accounts.changePassword(user.getUsername(), request.currentPassword(), request.password()); return Map.of("message", "Password updated. Sign in again");
    }
}
