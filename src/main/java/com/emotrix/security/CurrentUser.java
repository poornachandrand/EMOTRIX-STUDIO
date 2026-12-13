package com.emotrix.security;

import com.emotrix.entity.AppUser;
import com.emotrix.exception.NotFoundException;
import com.emotrix.repository.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {
    private final AppUserRepository users;
    public CurrentUser(AppUserRepository users) { this.users = users; }
    public AppUser require(Authentication auth) {
        return users.findByEmailIgnoreCase(auth.getName()).orElseThrow(() -> new NotFoundException("User not found"));
    }
}
