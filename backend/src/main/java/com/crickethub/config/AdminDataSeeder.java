package com.crickethub.config;

import com.crickethub.entity.Role;
import com.crickethub.entity.User;
import com.crickethub.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminDataSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminDataSeeder(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.admin.email:}") String adminEmail,
        @Value("${app.admin.password:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
            log.info("ADMIN_EMAIL / ADMIN_PASSWORD not set; skipping admin account seed.");
            return;
        }
        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()
            || userRepository.existsByUsernameIgnoreCase("admin")) {
            log.info("Admin account already exists; skipping initial admin seed.");
            return;
        }
        User admin = new User();
        admin.setFullName("CricketHub Administrator");
        admin.setUsername("admin");
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setAccountRole(Role.ADMIN);
        admin.setEmailVerified(true);
        admin.setActive(true);
        userRepository.save(admin);
        log.info("Seeded initial ADMIN account for {}", normalizedEmail);
    }
}
