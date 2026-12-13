package com.emotrix.config;

import com.emotrix.entity.Role;
import com.emotrix.repository.AppUserRepository;
import com.emotrix.service.AccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Creates the first administrator from EMOTRIX_ADMIN_EMAIL / EMOTRIX_ADMIN_PASSWORD when both are set. */
@Configuration
public class AdminBootstrap {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    @Bean
    CommandLineRunner createAdmin(AccountService accounts, AppUserRepository users) {
        return args -> {
            String email = System.getenv("EMOTRIX_ADMIN_EMAIL");
            String pw = System.getenv("EMOTRIX_ADMIN_PASSWORD");
            if (email == null || pw == null || email.isBlank() || pw.isBlank()) return;
            if (users.existsByEmailIgnoreCase(email)) return;
            accounts.register(email, pw, "Administrator", Role.ADMIN);
            log.info("Administrator account created for {}", email);
        };
    }
}
