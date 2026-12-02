package com.smartorderlogistics.userservice.security;

import com.smartorderlogistics.userservice.entity.User;
import com.smartorderlogistics.userservice.entity.UserStatus;
import com.smartorderlogistics.userservice.repository.UserRepository;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtAuthenticationConverter
        implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UserRepository userRepository;

    public JwtAuthenticationConverter(
            UserRepository userRepository
    ) {
        this.userRepository = userRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {

        Number userIdClaim = jwt.getClaim("userId");

        if (userIdClaim == null) {
            throw new BadCredentialsException(
                    "JWT does not contain a valid userId"
            );
        }

        Long userId = userIdClaim.longValue();

        User user = userRepository.findById(userId)
                .orElseThrow(() ->
                        new BadCredentialsException(
                                "Authenticated user no longer exists"
                        )
                );

        validateUserStatus(user);

        List<String> roles =
                jwt.getClaimAsStringList("roles");

        if (roles == null) {
            roles = Collections.emptyList();
        }

        Collection<SimpleGrantedAuthority> authorities =
                roles.stream()
                        .map(role ->
                                new SimpleGrantedAuthority(
                                        "ROLE_" + role
                                )
                        )
                        .collect(Collectors.toList());

        return new JwtAuthenticationToken(
                jwt,
                authorities,
                jwt.getSubject()
        );
    }

    private void validateUserStatus(User user) {

        if (user.getStatus() == UserStatus.LOCKED) {
            throw new BadCredentialsException(
                    "User account is locked"
            );
        }

        if (user.getStatus() == UserStatus.INACTIVE) {
            throw new BadCredentialsException(
                    "User account is inactive"
            );
        }

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BadCredentialsException(
                    "User account is not active"
            );
        }
    }
}