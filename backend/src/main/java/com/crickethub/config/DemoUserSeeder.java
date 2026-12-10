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
public class DemoUserSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoUserSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String demoEmail;
    private final String demoPassword;

    public DemoUserSeeder(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        @Value("${app.demo-user.email:}") String demoEmail,
        @Value("${app.demo-user.password:}") String demoPassword
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.demoEmail = demoEmail;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (demoEmail == null || demoEmail.isBlank() || demoPassword == null || demoPassword.isBlank()) {
            return;
        }
        String normalizedEmail = demoEmail.trim().toLowerCase();
        if (userRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
            return;
        }

        String baseUsername = "demo_player";
        String username = userRepository.existsByUsernameIgnoreCase(baseUsername)
            ? baseUsername + "_" + System.currentTimeMillis()
            : baseUsername;

        User demoUser = new User();
        demoUser.setFullName("Demo Player");
        demoUser.setUsername(username);
        demoUser.setEmail(normalizedEmail);
        demoUser.setPasswordHash(passwordEncoder.encode(demoPassword));
        demoUser.setAccountRole(Role.PLAYER);
        demoUser.setEmailVerified(true);
        demoUser.setActive(true);
        userRepository.save(demoUser);
        log.info("Seeded non-admin demo user account for {}", normalizedEmail);
    }
}
