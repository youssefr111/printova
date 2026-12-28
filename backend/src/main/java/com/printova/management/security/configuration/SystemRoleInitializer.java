package com.printova.management.security.configuration;

import com.printova.management.model.user.Role;
import com.printova.management.model.user.User;
import com.printova.management.repository.user.RoleRepository;
import com.printova.management.repository.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Creates the roles, and the first admin account when ADMIN_PASSWORD is set.
 * Demo accounts are created by {@link DemoUserInitializer} in development only.
 */
@Component
@Order(1)
@Transactional
public class SystemRoleInitializer implements CommandLineRunner {

    static final String ADMIN_EMAIL = "admin@printova.com";
    static final int MIN_ADMIN_PASSWORD_LENGTH = 12;

    private static final Logger log = LoggerFactory.getLogger(SystemRoleInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;

    public SystemRoleInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_PASSWORD:}") String adminPassword
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        Role adminRole = createRoleIfNotExists("ADMIN");
        List.of("MANAGER", "DELIVERY", "TECHNICIAN", "CUSTOMER").forEach(this::createRoleIfNotExists);

        createAdminIfConfigured(adminRole);
    }

    private void createAdminIfConfigured(Role adminRole) {
        if (adminPassword.isBlank() || userRepository.findByEmail(ADMIN_EMAIL).isPresent()) {
            return;
        }

        if (adminPassword.length() < MIN_ADMIN_PASSWORD_LENGTH) {
            throw new IllegalStateException(
                    "ADMIN_PASSWORD must be at least " + MIN_ADMIN_PASSWORD_LENGTH + " characters");
        }

        userRepository.save(User.builder()
                .firstName("Admin")
                .lastName("Printova")
                .email(ADMIN_EMAIL)
                .password(passwordEncoder.encode(adminPassword))
                .address("HQ")
                .phone("100000000")
                .roles(new HashSet<>(Set.of(adminRole)))
                .build());

        log.info("Created the first admin account");
    }

    private Role createRoleIfNotExists(String roleName) {
        return roleRepository.findByRoleNameIgnoreCase(roleName)
                .orElseGet(() ->
                        roleRepository.save(
                                Role.builder()
                                        .roleName(roleName)
                                        .build()
                        )
                );
    }
}
