package com.integralab.auth;

import com.integralab.users.*;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.jdbc.core.JdbcTemplate;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

@Service
public class AccountSecurityService {
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final AccountMailService mail;
    private final EntityManager entities;
    private final SecureRandom random = new SecureRandom();
    public AccountSecurityService(UserRepository users, JdbcTemplate jdbc, PasswordEncoder passwords,
                                  AccountMailService mail, EntityManager entities) {
        this.users = users; this.jdbc = jdbc; this.passwords = passwords; this.mail = mail; this.entities = entities;
    }
    @Transactional
    public void requestToken(String email, String purpose) {
        mail.requireAvailable();
        users.findByTypedEmail(email).ifPresent(found -> {
            User user = lock(found.getId());
            if (purpose.equals("VERIFY") && user.isEmailVerified()) return;
            jdbc.update("delete from account_tokens where expires_at < current_timestamp or (user_id = ? and purpose = ?)", user.getId(), purpose);
            byte[] bytes = new byte[32]; random.nextBytes(bytes);
            String token = HexFormat.of().formatHex(bytes);
            jdbc.update("insert into account_tokens(token_hash, user_id, purpose, expires_at) values (?, ?, ?, current_timestamp + interval '30 minutes')",
                    hash(token), user.getId(), purpose);
            mail.sendToken(user.getEmail(), purpose, token);
        });
    }
    @Transactional
    public void consumeToken(String token, String purpose, String newPassword) {
        if (token == null || !token.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid or expired link");
        var ids = jdbc.queryForList("select user_id from account_tokens where token_hash = ? and purpose = ?", UUID.class, hash(token), purpose);
        if (ids.isEmpty()) throw new IllegalArgumentException("Invalid or expired link");
        User user = lock(ids.get(0));
        int used = jdbc.update("update account_tokens set used_at = current_timestamp where token_hash = ? and purpose = ? and used_at is null and expires_at > current_timestamp", hash(token), purpose);
        if (used != 1) throw new IllegalArgumentException("Invalid or expired link");
        if (purpose.equals("VERIFY")) user.verifyEmail();
        else { user.changePassword(passwords.encode(newPassword)); jdbc.update("delete from account_tokens where user_id = ? and purpose = 'RESET'", user.getId()); }
        users.save(user);
    }
    @Transactional
    public void logout(String email) { var user = lock(users.findByEmail(email).orElseThrow().getId()); user.revokeSessions(); users.save(user); }
    @Transactional
    public void changePassword(String email, String current, String replacement) {
        var user = lock(users.findByEmail(email).orElseThrow().getId());
        if (!passwords.matches(current, user.getPasswordHash())) throw new IllegalArgumentException("Current password is incorrect");
        user.changePassword(passwords.encode(replacement)); users.save(user);
        jdbc.update("delete from account_tokens where user_id = ? and purpose = 'RESET'", user.getId());
    }
    private User lock(UUID id) {
        var user = users.findByIdForUpdate(id).orElseThrow(); entities.refresh(user); return user;
    }
    private String hash(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
