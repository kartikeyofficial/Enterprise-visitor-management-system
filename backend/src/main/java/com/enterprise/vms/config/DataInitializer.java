package com.enterprise.vms.config;

import com.enterprise.vms.model.Role;
import com.enterprise.vms.model.User;
import com.enterprise.vms.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.default-password:}")
    private String adminPassword;

    @Value("${app.admin.first-name:System}")
    private String adminFirstName;

    @Value("${app.admin.last-name:Administrator}")
    private String adminLastName;

    @Value("${app.admin.phone:}")
    private String adminPhone;

    @Value("${app.admin.company:Enterprise Headquarters}")
    private String adminCompany;

    public DataInitializer(UserRepository userRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedOrSyncAdminUser();
    }

    public void seedOrSyncAdminUser() {
        if (adminEmail == null || adminEmail.isBlank()) {
            logger.warn("Admin email is not configured; skipping default admin initialization.");
            return;
        }

        String cleanEmail = adminEmail.trim().toLowerCase();
        Optional<User> existingOpt = userRepository.findByEmail(cleanEmail);

        if (existingOpt.isEmpty()) {
            User admin = new User();
            admin.setEmail(cleanEmail);
            if (adminPassword != null && !adminPassword.isBlank()) {
                admin.setPassword(passwordEncoder.encode(adminPassword));
            }
            admin.setFirstName(adminFirstName);
            admin.setLastName(adminLastName);
            admin.setPhone(adminPhone);
            admin.setCompany(adminCompany);
            admin.setRole(Role.ROLE_ADMIN);
            admin.setEmailVerified(true);
            admin.setAadhaarVerified(true);

            userRepository.save(admin);
            logger.info("Initial administrator account seeded from configuration.");
        } else if (adminPassword != null && !adminPassword.isBlank()) {
            User existing = existingOpt.get();
            if (existing.getRole() == Role.ROLE_ADMIN
                    && (existing.getPassword() == null || !passwordEncoder.matches(adminPassword, existing.getPassword()))) {
                existing.setPassword(passwordEncoder.encode(adminPassword));
                userRepository.save(existing);
                logger.info("Administrator login password updated from configuration.");
            }
        }
    }
}
