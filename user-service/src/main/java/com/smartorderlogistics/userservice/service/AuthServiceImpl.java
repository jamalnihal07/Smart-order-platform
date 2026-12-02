package com.smartorderlogistics.userservice.service;

import com.smartorderlogistics.userservice.dto.request.LoginRequest;
import com.smartorderlogistics.userservice.dto.response.LoginResponse;
import com.smartorderlogistics.userservice.entity.Role;
import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.exception.InvalidCredentialsException;
import com.smartorderlogistics.userservice.exception.UserNotActiveException;
import com.smartorderlogistics.userservice.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String normalizedEmail = normalizeEmail(request.getEmail());

        User user;

        try {
            user = userService.getUserByEmail(normalizedEmail);
        } catch (RuntimeException ex) {
            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UserNotActiveException(
                    "User account is not active"
            );
        }

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash()
        )) {
            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        String accessToken = jwtService.generateToken(user);

        Set<String> roles = user.getRoles()
                .stream()
                .map(Role::getName)
                .map(Enum::name)
                .collect(Collectors.toSet());

        return new LoginResponse(
                accessToken,
                "Bearer",
                jwtService.getExpiration(),
                user.getId(),
                user.getEmail(),
                roles
        );
    }

    private String normalizeEmail(String email) {

        if (email == null) {
            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        String normalizedEmail = email
                .trim()
                .toLowerCase(Locale.ROOT);

        if (normalizedEmail.isBlank()) {
            throw new InvalidCredentialsException(
                    "Invalid email or password"
            );
        }

        return normalizedEmail;
    }
}