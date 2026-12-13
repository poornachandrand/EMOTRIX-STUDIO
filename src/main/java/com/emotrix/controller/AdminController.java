package com.emotrix.controller;

import com.emotrix.dto.Dtos.RegisterRequest;
import com.emotrix.entity.Role;
import com.emotrix.repository.AppUserRepository;
import com.emotrix.service.AccountService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

/** Administrators manage accounts only. No endpoint exposes journals, moods or biometric results. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AppUserRepository users;
    private final AccountService accounts;

    public AdminController(AppUserRepository users, AccountService accounts) { this.users = users; this.accounts = accounts; }

    @GetMapping("/users")
    public List<Map<String, Object>> list() {
        return users.findAll().stream().map(u -> Map.<String, Object>of("id", u.id, "email", u.email,
                "role", u.role.name(), "enabled", u.enabled)).toList();
    }

    @PostMapping("/counselors")
    public Map<String, Object> createCounselor(@Valid @RequestBody RegisterRequest r) {
        var u = accounts.register(r.email(), r.password(), r.fullName(), Role.COUNSELOR);
        return Map.of("id", u.id, "role", u.role.name());
    }
}
