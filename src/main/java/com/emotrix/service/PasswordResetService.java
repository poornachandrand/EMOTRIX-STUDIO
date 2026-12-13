package com.emotrix.service;

import com.emotrix.entity.AppUser;
import com.emotrix.exception.NotFoundException;
import com.emotrix.repository.AppUserRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Password reset workflow. No mail server is configured, so the token is written to the server log where an
 * email would normally be sent. Tokens are single-use, expire after 30 minutes, and live in memory only.
 * Replace logToken() with real email delivery before production use.
 */
@Service
public class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private record Entry(Long userId, Instant expires) { }

    private final ConcurrentHashMap<String, Entry> tokens = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final AppUserRepository users;
    private final AccountService accounts;

    public PasswordResetService(AppUserRepository users, AccountService accounts) { this.users = users; this.accounts = accounts; }

    /** Always completes silently so the endpoint does not reveal which emails are registered. */
    public void request(String email) {
        users.findByEmailIgnoreCase(email).ifPresent(u -> {
            byte[] b = new byte[24]; random.nextBytes(b);
            String token = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
            tokens.put(token, new Entry(u.id, Instant.now().plusSeconds(1800)));
            logToken(u, token);
        });
    }

    public void confirm(String token, String newPassword) {
        Entry e = tokens.remove(token);
        if (e == null || e.expires().isBefore(Instant.now())) throw new IllegalArgumentException("Reset token is invalid or expired");
        AppUser u = users.findById(e.userId()).orElseThrow(() -> new NotFoundException("User not found"));
        accounts.changePassword(u, newPassword);
    }

    private void logToken(AppUser u, String token) {
        log.info("PASSWORD RESET (demo delivery) for user {}: token={}", u.id, token);
    }
}
