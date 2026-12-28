package com.printova.management.security.configuration;

import com.printova.management.model.user.Role;
import com.printova.management.model.user.User;
import com.printova.management.repository.user.RoleRepository;
import com.printova.management.repository.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.Set;

/**
 * Creates sample accounts with a shared, publicly known password.
 * Runs in the "dev" profile only and must never run in production.
 */
@Component
@Profile("dev")
@Order(2)
@RequiredArgsConstructor
@Transactional
public class DemoUserInitializer implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "password";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // Admin
        createUserIfNotExists("Admin", "Printova", SystemRoleInitializer.ADMIN_EMAIL, "HQ", "100000000", "ADMIN");

        // Managers
        createUserIfNotExists("Manager", "Printova", "manager@printova.com", "Office", "100000001", "MANAGER");
        createUserIfNotExists("Manager2", "Printova", "manager2@printova.com", "Office", "100000002", "MANAGER");

        // Delivery
        createUserIfNotExists("Delivery", "Printova", "delivery@printova.com", "Warehouse", "100000003", "DELIVERY");
        createUserIfNotExists("Delivery2", "Printova", "delivery2@printova.com", "Warehouse", "100000004", "DELIVERY");

        // Technicians
        createUserIfNotExists("Technician", "Printova", "technician@printova.com", "Workshop", "100000005", "TECHNICIAN");
        createUserIfNotExists("Technician2", "Printova", "technician2@printova.com", "Workshop", "100000006", "TECHNICIAN");

        // Customers
        createUserIfNotExists("Youssef", "Ramadan", "youssef@printova.com", "City", "200000001", "CUSTOMER");
        createUserIfNotExists("Mohammed", "Attia", "mohammed@printova.com", "City", "200000002", "CUSTOMER");
        createUserIfNotExists("Moaz", "Mohammed", "moaz@printova.com", "City", "200000003", "CUSTOMER");
        createUserIfNotExists("Saif", "Desoky", "saif@printova.com", "City", "200000004", "CUSTOMER");
        createUserIfNotExists("Ahmed", "Tarek", "ahmed@printova.com", "City", "200000005", "CUSTOMER");
        createUserIfNotExists("Omar", "Atef", "omar@printova.com", "City", "200000006", "CUSTOMER");
    }

    private void createUserIfNotExists(
            String firstName,
            String lastName,
            String email,
            String address,
            String phone,
            String roleName
    ) {
        if (userRepository.findByEmail(email).isPresent()) {
            return;
        }

        Role role = roleRepository.findByRoleNameIgnoreCase(roleName)
                .orElseThrow(() -> new IllegalStateException("Role not found: " + roleName));

        userRepository.save(User.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .password(passwordEncoder.encode(DEMO_PASSWORD))
                .address(address)
                .phone(phone)
                .roles(new HashSet<>(Set.of(role)))
                .build());
    }
}
