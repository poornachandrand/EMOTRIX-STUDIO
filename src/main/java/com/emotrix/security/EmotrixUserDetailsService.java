package com.emotrix.security;

import com.emotrix.entity.AppUser;
import com.emotrix.repository.AppUserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EmotrixUserDetailsService implements UserDetailsService {
    private final AppUserRepository users;
    public EmotrixUserDetailsService(AppUserRepository users) { this.users = users; }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        AppUser u = users.findByEmailIgnoreCase(email).orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return new User(u.email, u.passwordHash, u.enabled, true, true, true,
                List.of(new SimpleGrantedAuthority("ROLE_" + u.role.name())));
    }
}
