package com.emotrix.controller;

import com.emotrix.dto.Dtos.*;
import com.emotrix.entity.AppUser;
import com.emotrix.entity.Role;
import com.emotrix.service.AccountService;
import com.emotrix.service.PasswordResetService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AccountService accounts;
    private final PasswordResetService reset;

    public AuthController(AccountService accounts, PasswordResetService reset) { this.accounts = accounts; this.reset = reset; }

    /** Public registration always creates a STUDENT. Counselors are created by an administrator. */
    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterRequest r) {
        AppUser u = accounts.register(r.email(), r.password(), r.fullName(), Role.STUDENT);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", u.id, "email", u.email, "role", u.role.name()));
    }

    @PostMapping("/password-reset/request")
    public Map<String, String> requestReset(@Valid @RequestBody PasswordResetRequest r) {
        reset.request(r.email());
        return Map.of("message", "If that email is registered, reset instructions have been issued.");
    }

    @PostMapping("/password-reset/confirm")
    public Map<String, String> confirmReset(@Valid @RequestBody PasswordResetConfirm r) {
        reset.confirm(r.token(), r.newPassword());
        return Map.of("message", "Password updated.");
    }
}
