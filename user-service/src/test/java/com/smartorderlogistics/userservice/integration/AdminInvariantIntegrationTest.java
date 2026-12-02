package com.smartorderlogistics.userservice.integration;

import com.smartorderlogistics.userservice.entity.Role;
import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.exception.AdminRoleInvariantException;
import com.smartorderlogistics.userservice.repository.RoleRepository;
import com.smartorderlogistics.userservice.repository.UserRepository;
import com.smartorderlogistics.userservice.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AdminInvariantIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private Role userRole;
    private Role adminRole;

    @BeforeEach
    void setUp() {

        userRepository.deleteAll();

        userRole = roleRepository
                .findByName(RoleName.USER)
                .orElseThrow();

        adminRole = roleRepository
                .findByName(RoleName.ADMIN)
                .orElseThrow();
    }

    @Test
    void lastActiveAdminCannotBeDeactivated()
    {
        User admin = createUser(
                "Primary",
                "Admin",
                "primary-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        AdminRoleInvariantException exception =
                assertThrows(
                        AdminRoleInvariantException.class,
                        () -> userService.changeUserStatus(
                                admin.getId(),
                                "INACTIVE"
                        )
                );

        assertEquals(
                "The last active administrator cannot " +
                "be deactivated or locked",
                exception.getMessage()
        );

        User unchanged =
                userRepository.findById(admin.getId())
                        .orElseThrow();

        assertEquals(
                UserStatus.ACTIVE,
                unchanged.getStatus()
        );
    }

    @Test
    void lastActiveAdminCannotBeLocked()
    {
        User admin = createUser(
                "Primary",
                "Admin",
                "primary-lock-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        AdminRoleInvariantException exception =
                assertThrows(
                        AdminRoleInvariantException.class,
                        () -> userService.changeUserStatus(
                                admin.getId(),
                                "LOCKED"
                        )
                );

        assertEquals(
                "The last active administrator cannot " +
                "be deactivated or locked",
                exception.getMessage()
        );

        User unchanged =
                userRepository.findById(admin.getId())
                        .orElseThrow();

        assertEquals(
                UserStatus.ACTIVE,
                unchanged.getStatus()
        );
    }

    @Test
    void lastActiveAdminCannotLoseAdminRole()
    {
        User admin = createUser(
                "Primary",
                "Admin",
                "primary-remove-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        AdminRoleInvariantException exception =
                assertThrows(
                        AdminRoleInvariantException.class,
                        () -> userService.removeRole(
                                admin.getId(),
                                RoleName.ADMIN
                        )
                );

        assertEquals(
                "The last active administrator cannot " +
                "have the ADMIN role removed",
                exception.getMessage()
        );

        User unchanged =
                userRepository.findByIdWithRoles(
                        admin.getId()
                ).orElseThrow();

        assertTrue(
                unchanged.getRoles()
                        .stream()
                        .anyMatch(role ->
                                role.getName() == RoleName.ADMIN
                        )
        );
    }

    @Test
    void activeAdminCanBeDeactivatedWhenAnotherActiveAdminExists()
    {
        User firstAdmin = createUser(
                "First",
                "Admin",
                "first-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        createUser(
                "Second",
                "Admin",
                "second-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        userService.changeUserStatus(
                firstAdmin.getId(),
                "INACTIVE"
        );

        User updated =
                userRepository.findById(firstAdmin.getId())
                        .orElseThrow();

        assertEquals(
                UserStatus.INACTIVE,
                updated.getStatus()
        );
    }

    @Test
    void activeAdminCanBeLockedWhenAnotherActiveAdminExists()
    {
        User firstAdmin = createUser(
                "First",
                "Admin",
                "first-lock-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        createUser(
                "Second",
                "Admin",
                "second-lock-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        userService.changeUserStatus(
                firstAdmin.getId(),
                "LOCKED"
        );

        User updated =
                userRepository.findById(firstAdmin.getId())
                        .orElseThrow();

        assertEquals(
                UserStatus.LOCKED,
                updated.getStatus()
        );
    }

    @Test
    void adminCanLoseAdminRoleWhenAnotherActiveAdminExists()
    {
        User firstAdmin = createUser(
                "First",
                "Admin",
                "first-remove-role@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        createUser(
                "Second",
                "Admin",
                "second-remove-role@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        userService.removeRole(
                firstAdmin.getId(),
                RoleName.ADMIN
        );

        User updated =
                userRepository.findByIdWithRoles(
                        firstAdmin.getId()
                ).orElseThrow();

        assertTrue(
                updated.getRoles()
                        .stream()
                        .noneMatch(role ->
                                role.getName() == RoleName.ADMIN
                        )
        );

        assertTrue(
                updated.getRoles()
                        .stream()
                        .anyMatch(role ->
                                role.getName() == RoleName.USER
                        )
        );
    }

    @Test
    void inactiveAdminCanLoseAdminRoleWithoutViolatingActiveAdminInvariant()
    {
        User inactiveAdmin = createUser(
                "Inactive",
                "Admin",
                "inactive-admin@test.com",
                UserStatus.INACTIVE,
                adminRole
        );

        userService.removeRole(
                inactiveAdmin.getId(),
                RoleName.ADMIN
        );

        User updated =
                userRepository.findByIdWithRoles(
                        inactiveAdmin.getId()
                ).orElseThrow();

        assertTrue(
                updated.getRoles()
                        .stream()
                        .noneMatch(role ->
                                role.getName() == RoleName.ADMIN
                        )
        );

        assertTrue(
                updated.getRoles()
                        .stream()
                        .anyMatch(role ->
                                role.getName() == RoleName.USER
                        )
        );
    }

    @Test
    void assigningAdminRoleShouldSucceed()
    {
        User user = createUser(
                "Normal",
                "User",
                "assign-admin@test.com",
                UserStatus.ACTIVE,
                userRole
        );

        userService.assignRole(
                user.getId(),
                RoleName.ADMIN
        );

        User updated =
                userRepository.findByIdWithRoles(
                        user.getId()
                ).orElseThrow();

        assertTrue(
                updated.getRoles()
                        .stream()
                        .anyMatch(role ->
                                role.getName() == RoleName.ADMIN
                        )
        );
    }

    @Test
    void assigningExistingAdminRoleShouldBeIdempotent()
    {
        User admin = createUser(
                "Existing",
                "Admin",
                "existing-admin@test.com",
                UserStatus.ACTIVE,
                adminRole
        );

        userService.assignRole(
                admin.getId(),
                RoleName.ADMIN
        );

        User updated =
                userRepository.findByIdWithRoles(
                        admin.getId()
                ).orElseThrow();

        long adminRoleCount =
                updated.getRoles()
                        .stream()
                        .filter(role ->
                                role.getName() == RoleName.ADMIN
                        )
                        .count();

        assertEquals(
                1,
                adminRoleCount
        );
    }

    private User createUser(
            String firstName,
            String lastName,
            String email,
            UserStatus status,
            Role role
    ) {

        User user = new User(
                firstName,
                lastName,
                email,
                "test-password-hash",
                status
        );

        user.addRole(role);

        if (role.getName() == RoleName.ADMIN
                && user.getRoles().stream()
                .noneMatch(existingRole ->
                        existingRole.getName() == RoleName.USER
                )) {

            user.addRole(userRole);
        }

        return userRepository.saveAndFlush(user);
    }
}