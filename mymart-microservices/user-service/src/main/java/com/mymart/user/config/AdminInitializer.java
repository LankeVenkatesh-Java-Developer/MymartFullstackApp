package com.mymart.user.config;

import com.mymart.user.entity.Role;
import com.mymart.user.entity.User;
import com.mymart.user.entity.UserStatus;
import com.mymart.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.init-email:admin@mymart.com}")
    private String adminEmail;

    @Value("${app.admin.init-password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminPassword == null || adminPassword.isBlank()) {
            log.info("ADMIN_INIT_PASSWORD not set - skipping admin account initialization");
            return;
        }
        if (adminPassword.length() < 8) {
            log.warn("ADMIN_INIT_PASSWORD must be at least 8 characters - skipping admin initialization");
            return;
        }
        String email = adminEmail.trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            log.info("Admin account {} already exists - skipping initialization", email);
            return;
        }
        User admin = User.builder()
                .firstName("Admin")
                .lastName("MyMart")
                .email(email)
                .mobile("9999999999")
                .passwordHash(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        userRepository.save(admin);
        log.info("Admin account created: {}", email);
    }
}
