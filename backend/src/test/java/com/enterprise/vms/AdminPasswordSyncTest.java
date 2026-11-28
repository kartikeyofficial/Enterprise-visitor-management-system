package com.enterprise.vms;

import com.enterprise.vms.config.DataInitializer;
import com.enterprise.vms.model.Role;
import com.enterprise.vms.model.User;
import com.enterprise.vms.repository.UserRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
public class AdminPasswordSyncTest {

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.default-password}")
    private String configuredPassword;

    @Test
    public void testAdminPasswordSyncUpdatesExistingAdmin() {
        User admin = userRepository.findByEmail(adminEmail.trim().toLowerCase()).orElseThrow();
        Assertions.assertEquals(Role.ROLE_ADMIN, admin.getRole());

        // Simulate existing database row holding an older password hash
        admin.setPassword(passwordEncoder.encode("OldPassword@999"));
        userRepository.save(admin);

        // Running DataInitializer syncs the stored hash with app.admin.default-password
        dataInitializer.seedOrSyncAdminUser();

        User refreshed = userRepository.findByEmail(adminEmail.trim().toLowerCase()).orElseThrow();
        Assertions.assertTrue(passwordEncoder.matches(configuredPassword, refreshed.getPassword()));
    }
}
