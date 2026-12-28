package com.printova.management.security.configuration;

import com.printova.management.model.user.Role;
import com.printova.management.model.user.User;
import com.printova.management.repository.user.RoleRepository;
import com.printova.management.repository.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultAccountsTest {

    private final Map<String, User> users = new HashMap<>();
    private final Map<String, Role> roles = new HashMap<>();
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private ApplicationContextRunner app;

    @BeforeEach
    void setUp() {
        UserRepository userRepository = mock(UserRepository.class);
        RoleRepository roleRepository = mock(RoleRepository.class);
        when(userRepository.findByEmail(anyString()))
                .thenAnswer(call -> Optional.ofNullable(users.get(call.<String>getArgument(0))));
        when(userRepository.save(any(User.class))).thenAnswer(call -> {
            User user = call.getArgument(0);
            users.put(user.getEmail(), user);
            return user;
        });
        when(roleRepository.findByRoleNameIgnoreCase(anyString()))
                .thenAnswer(call -> Optional.ofNullable(roles.get(call.<String>getArgument(0))));
        when(roleRepository.save(any(Role.class))).thenAnswer(call -> {
            Role role = call.getArgument(0);
            roles.put(role.getRoleName(), role);
            return role;
        });

        app = new ApplicationContextRunner()
                .withBean(UserRepository.class, () -> userRepository)
                .withBean(RoleRepository.class, () -> roleRepository)
                .withBean(PasswordEncoder.class, () -> encoder)
                .withUserConfiguration(SystemRoleInitializer.class, DemoUserInitializer.class);
    }

    private void start(String profile, String adminPassword) {
        app.withPropertyValues("spring.profiles.active=" + profile, "ADMIN_PASSWORD=" + adminPassword)
                .run(context -> {
                    for (CommandLineRunner runner
                            : context.getBeanProvider(CommandLineRunner.class).orderedStream().toList()) {
                        runner.run();
                    }
                });
    }

    @Test
    void productionCreatesRolesButNoAccounts() {
        start("prod", "");

        assertThat(roles).containsOnlyKeys("ADMIN", "MANAGER", "DELIVERY", "TECHNICIAN", "CUSTOMER");
        assertThat(users).isEmpty();
    }

    @Test
    void productionCreatesOnlyTheAdminWithTheGivenPassword() {
        start("prod", "a-long-test-password");

        assertThat(users).containsOnlyKeys(SystemRoleInitializer.ADMIN_EMAIL);
        User admin = users.get(SystemRoleInitializer.ADMIN_EMAIL);
        assertThat(encoder.matches("a-long-test-password", admin.getPassword())).isTrue();
        assertThat(admin.getRoles()).extracting(Role::getRoleName).containsExactly("ADMIN");
    }

    @Test
    void shortAdminPasswordIsRejected() {
        assertThatThrownBy(() -> start("prod", "password")).hasStackTraceContaining("ADMIN_PASSWORD");
        assertThat(users).isEmpty();
    }

    @Test
    void existingAdminIsNotChanged() {
        User existing = User.builder().email(SystemRoleInitializer.ADMIN_EMAIL).password("unchanged").build();
        users.put(existing.getEmail(), existing);

        start("prod", "a-long-test-password");

        assertThat(users.get(existing.getEmail()).getPassword()).isEqualTo("unchanged");
    }

    @Test
    void developmentStillCreatesDemoAccounts() {
        start("dev", "");

        assertThat(users).hasSize(13);
        assertThat(encoder.matches("password", users.get("manager@printova.com").getPassword())).isTrue();
    }
}
