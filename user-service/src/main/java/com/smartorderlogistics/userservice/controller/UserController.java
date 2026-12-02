package com.smartorderlogistics.userservice.controller;

import com.smartorderlogistics.userservice.dto.request.ChangePasswordRequest;
import com.smartorderlogistics.userservice.dto.request.RoleRequest;
import com.smartorderlogistics.userservice.dto.request.UserRegistrationRequest;
import com.smartorderlogistics.userservice.dto.request.UserStatusRequest;
import com.smartorderlogistics.userservice.dto.request.UserUpdateRequest;
import com.smartorderlogistics.userservice.dto.response.UserResponse;
import com.smartorderlogistics.userservice.entity.RoleName;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    public ResponseEntity<UserResponse> registerUser(
            @Valid @RequestBody UserRegistrationRequest request
    ) {
        User user = userService.registerUser(
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getPassword()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(UserResponse.from(user));
    }

    @GetMapping("/{userId}")
    @PreAuthorize(
           ("@userAuthorizationService.isOwner(#userId, authentication)")
            + " or hasRole('ADMIN')"
    )
    public ResponseEntity<UserResponse> getUserById(
            @PathVariable Long userId
    ) {
        User user = userService.getUserById(userId);

        return ResponseEntity.ok(
                UserResponse.from(user)
        );
    }

    @GetMapping("/email/{email}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> getUserByEmail(
            @PathVariable String email
    ) {
        User user = userService.getUserByEmail(email);

        return ResponseEntity.ok(
                UserResponse.from(user)
        );
    }

    @PatchMapping("/{userId}")
    @PreAuthorize(
            "@userAuthorizationService.isOwner(#userId, authentication)"
            + " or hasRole('ADMIN')"
    )
    public ResponseEntity<UserResponse> updateProfile(
            @PathVariable Long userId,
            @Valid @RequestBody UserUpdateRequest request
    ) {
        userService.updateProfile(
                userId,
                request.getFirstName(),
                request.getLastName()
        );

        User updatedUser = userService.getUserById(userId);

        return ResponseEntity.ok(
                UserResponse.from(updatedUser)
        );
    }

    @PatchMapping("/{userId}/password")
    @PreAuthorize(
            "@userAuthorizationService.isOwner(#userId, authentication)"
    )
    public ResponseEntity<Void> changePassword(
            @PathVariable Long userId,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userService.changePassword(
                userId,
                request.getCurrentPassword(),
                request.getNewPassword()
        );

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> changeUserStatus(
            @PathVariable Long userId,
            @Valid @RequestBody UserStatusRequest request
    ) {
        userService.changeUserStatus(
                userId,
                request.getStatus().name()
        );

        User updatedUser = userService.getUserById(userId);

        return ResponseEntity.ok(
                UserResponse.from(updatedUser)
        );
    }

    @PostMapping("/{userId}/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> assignRole(
            @PathVariable Long userId,
            @Valid @RequestBody RoleRequest request
    ) {
        userService.assignRole(
                userId,
                request.getRole()
        );

        User updatedUser = userService.getUserById(userId);

        return ResponseEntity.ok(
                UserResponse.from(updatedUser)
        );
    }

    @DeleteMapping("/{userId}/roles/{role}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> removeRole(
            @PathVariable Long userId,
            @PathVariable RoleName role
    ) {
        userService.removeRole(
                userId,
                role
        );

        User updatedUser = userService.getUserById(userId);

        return ResponseEntity.ok(
                UserResponse.from(updatedUser)
        );
    }
}