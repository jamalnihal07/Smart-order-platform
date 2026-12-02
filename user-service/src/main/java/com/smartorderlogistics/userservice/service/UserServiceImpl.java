package com.smartorderlogistics.userservice.service;

import com.smartorderlogistics.userservice.entity.AdminInvariantLock;
import com.smartorderlogistics.userservice.entity.Role;
import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.exception.AdminRoleInvariantException;
import com.smartorderlogistics.userservice.exception.InvalidCredentialsException;
import com.smartorderlogistics.userservice.exception.InvalidUserStatusException;
import com.smartorderlogistics.userservice.exception.RoleNotFoundException;
import com.smartorderlogistics.userservice.exception.RoleNotAssignedException;
import com.smartorderlogistics.userservice.exception.UserAlreadyExistsException;
import com.smartorderlogistics.userservice.exception.UserNotFoundException;
import com.smartorderlogistics.userservice.repository.AdminInvariantLockRepository;
import com.smartorderlogistics.userservice.repository.RoleRepository;
import com.smartorderlogistics.userservice.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AdminInvariantLockRepository adminInvariantLockRepository;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            AdminInvariantLockRepository adminInvariantLockRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.adminInvariantLockRepository =
                adminInvariantLockRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public User registerUser(
            String firstName,
            String lastName,
            String email,
            String rawPassword
    ) {
        String normalizedEmail = normalizeEmail(email);

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new UserAlreadyExistsException(
                    "User already exists with email: " + normalizedEmail
            );
        }

        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseThrow(() -> new RoleNotFoundException(
                        "Default USER role not found"
                ));

        String passwordHash =
                passwordEncoder.encode(rawPassword);

        User user = new User(
                firstName.trim(),
                lastName.trim(),
                normalizedEmail,
                passwordHash,
                UserStatus.ACTIVE
        );

        user.addRole(userRole);

        return userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserById(Long userId) {
        return userRepository.findByIdWithRoles(userId)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found with id: " + userId
                ));
    }

    @Override
    @Transactional(readOnly = true)
    public User getUserByEmail(String email) {
        String normalizedEmail = normalizeEmail(email);

        return userRepository.findByEmailWithRoles(normalizedEmail)
                .orElseThrow(() -> new UserNotFoundException(
                        "User not found with email: " + normalizedEmail
                ));
    }

    @Override
    public void updateProfile(
            Long userId,
            String firstName,
            String lastName
    ) {
        User user = getUserById(userId);

        user.updateProfile(
                firstName.trim(),
                lastName.trim()
        );

        userRepository.save(user);
    }

    @Override
    public void changePassword(
            Long userId,
            String currentPassword,
            String newPassword
    ) {
        User user = getUserById(userId);

        if (!passwordEncoder.matches(
                currentPassword,
                user.getPasswordHash()
        )) {
            throw new InvalidCredentialsException(
                    "Current password is incorrect"
            );
        }

        if (passwordEncoder.matches(
                newPassword,
                user.getPasswordHash()
        )) {
            throw new IllegalArgumentException(
                    "New password must be different from current password"
            );
        }

        String passwordHash =
                passwordEncoder.encode(newPassword);

        user.changePassword(passwordHash);

        userRepository.save(user);
    }

    @Override
    @Transactional
    public void changeUserStatus(
            Long userId,
            String status
    ) {
        UserStatus userStatus;

        try {
            userStatus = UserStatus.valueOf(
                    status.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException ex) {
            throw new InvalidUserStatusException(
                    "Invalid user status: " + status
            );
        }

        if (isPotentiallyAdminSensitiveStatus(userStatus)) {

            acquireAdminInvariantLock();

            User user = userRepository.findByIdWithRoles(userId)
                    .orElseThrow(() -> new UserNotFoundException(
                            "User not found with id: " + userId
                    ));

            if (user.getStatus() == userStatus) {
                return;
            }

            if (isRemovingActiveStatusFromLastAdmin(
                    user,
                    userStatus
            )) {
                throw new AdminRoleInvariantException(
                        "The last active administrator cannot " +
                        "be deactivated or locked"
                );
            }

            user.changeStatus(userStatus);

            userRepository.save(user);

            return;
        }

        User user = getUserById(userId);

        if (user.getStatus() == userStatus) {
            return;
        }

        user.changeStatus(userStatus);

        userRepository.save(user);
    }

    @Override
    @Transactional
    public void assignRole(
            Long userId,
            RoleName roleName
    ) {
        if (roleName == RoleName.ADMIN) {

            acquireAdminInvariantLock();

            User user = userRepository.findByIdWithRoles(userId)
                    .orElseThrow(() -> new UserNotFoundException(
                            "User not found with id: " + userId
                    ));

            Role role = roleRepository.findByName(roleName)
                    .orElseThrow(() -> new RoleNotFoundException(
                            "Role not found: " + roleName
                    ));

            if (user.getRoles().contains(role)) {
                return;
            }

            user.addRole(role);

            userRepository.save(user);

            return;
        }

        User user = getUserById(userId);

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException(
                        "Role not found: " + roleName
                ));

        if (user.getRoles().contains(role)) {
            return;
        }

        user.addRole(role);

        userRepository.save(user);
    }

    @Override
    @Transactional
    public void removeRole(
            Long userId,
            RoleName roleName
    ) {
        User user;

        if (roleName == RoleName.ADMIN) {

            acquireAdminInvariantLock();

            user = userRepository.findByIdWithRoles(userId)
                    .orElseThrow(() -> new UserNotFoundException(
                            "User not found with id: " + userId
                    ));

        } else {
            user = getUserById(userId);
        }

        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new RoleNotFoundException(
                        "Role not found: " + roleName
                ));

        if (!user.getRoles().contains(role)) {
            throw new RoleNotAssignedException(
                    "Role " + roleName +
                    " is not assigned to user with id: " + userId
            );
        }

        if (user.getRoles().size() == 1) {
            throw new AdminRoleInvariantException(
                    "A user must have at least one role"
            );
        }

        if (roleName == RoleName.ADMIN
                && user.getStatus() == UserStatus.ACTIVE) {

            long activeAdminCount =
                    userRepository.countUsersByRoleAndStatus(
                            RoleName.ADMIN,
                            UserStatus.ACTIVE
                    );

            if (activeAdminCount <= 1) {
                throw new AdminRoleInvariantException(
                        "The last active administrator cannot " +
                        "have the ADMIN role removed"
                );
            }
        }

        user.removeRole(role);

        userRepository.save(user);
    }

    private boolean isPotentiallyAdminSensitiveStatus(
            UserStatus newStatus
    ) {
        return newStatus == UserStatus.INACTIVE
                || newStatus == UserStatus.LOCKED;
    }

    private boolean isRemovingActiveStatusFromLastAdmin(
            User user,
            UserStatus newStatus
    ) {
        boolean isCurrentlyActive =
                user.getStatus() == UserStatus.ACTIVE;

        boolean isBecomingInactiveOrLocked =
                newStatus == UserStatus.INACTIVE
                        || newStatus == UserStatus.LOCKED;

        if (!isCurrentlyActive
                || !isBecomingInactiveOrLocked) {
            return false;
        }

        boolean hasAdminRole = user.getRoles()
                .stream()
                .anyMatch(role ->
                        role.getName() == RoleName.ADMIN
                );

        if (!hasAdminRole) {
            return false;
        }

        long activeAdminCount =
                userRepository.countUsersByRoleAndStatus(
                        RoleName.ADMIN,
                        UserStatus.ACTIVE
                );

        return activeAdminCount <= 1;
    }

    private void acquireAdminInvariantLock() {
        AdminInvariantLock lock =
                adminInvariantLockRepository
                        .findLockRowForUpdate()
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "Admin invariant lock row is missing"
                                )
                        );

        if (lock.getId() == null) {
            throw new IllegalStateException(
                    "Admin invariant lock row is invalid"
            );
        }
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            throw new IllegalArgumentException(
                    "Email must not be null"
            );
        }

        String normalizedEmail = email
                .trim()
                .toLowerCase(Locale.ROOT);

        if (normalizedEmail.isBlank()) {
            throw new IllegalArgumentException(
                    "Email must not be blank"
            );
        }

        return normalizedEmail;
    }
}