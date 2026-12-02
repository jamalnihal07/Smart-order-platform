package com.smartorderlogistics.userservice.integration;

import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.repository.UserRepository;
import com.smartorderlogistics.userservice.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
class UserRegistrationIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
    }

    @Test
    void registerUser_shouldCreateActiveUserWithUserRole()
    {
        User user = userService.registerUser(
                "Nihal",
                "Developer",
                "registration@test.com",
                "Password123!"
        );

        assertNotNull(user.getId());

        assertEquals(
                "registration@test.com",
                user.getEmail()
        );

        assertEquals(
                UserStatus.ACTIVE,
                user.getStatus()
        );

        assertTrue(
                user.getRoles()
                        .stream()
                        .anyMatch(role ->
                                role.getName() == RoleName.USER
                        )
        );

        assertFalse(
                user.getRoles()
                        .stream()
                        .anyMatch(role ->
                                role.getName() == RoleName.ADMIN
                        )
        );
    }

    @Test
    void registerUser_shouldStorePasswordAsHash()
    {
        String rawPassword =
                "Password123!";

        User user = userService.registerUser(
                "Password",
                "Test",
                "password-hash@test.com",
                rawPassword
        );

        assertNotNull(user.getPasswordHash());

        assertFalse(
                rawPassword.equals(
                        user.getPasswordHash()
                )
        );

        assertTrue(
                passwordEncoder.matches(
                        rawPassword,
                        user.getPasswordHash()
                )
        );
    }

    @Test
    void registerUser_shouldNormalizeEmail()
    {
        User user = userService.registerUser(
                "Email",
                "Test",
                "  TEST@Example.COM  ",
                "Password123!"
        );

        assertEquals(
                "test@example.com",
                user.getEmail()
        );
    }

    @Test
    void registerUser_shouldTrimNames()
    {
        User user = userService.registerUser(
                "  First  ",
                "  Last  ",
                "trim-name@test.com",
                "Password123!"
        );

        assertEquals(
                "First",
                user.getFirstName()
        );

        assertEquals(
                "Last",
                user.getLastName()
        );
    }
}