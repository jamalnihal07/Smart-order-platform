package com.smartorderlogistics.userservice.service;

import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;

public interface UserService {

    User registerUser(
            String firstName,
            String lastName,
            String email,
            String rawPassword
    );

    User getUserById(Long userId);

    User getUserByEmail(String email);

    void updateProfile(
            Long userId,
            String firstName,
            String lastName
    );

    void changePassword(
            Long userId,
            String currentPassword,
            String newPassword
    );

    void changeUserStatus(
            Long userId,
            String status
    );

    void assignRole(
            Long userId,
            RoleName roleName
    );

    void removeRole(
            Long userId,
            RoleName roleName
    );
}