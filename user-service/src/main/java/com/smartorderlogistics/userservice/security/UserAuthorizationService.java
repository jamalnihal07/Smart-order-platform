package com.smartorderlogistics.userservice.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component("userAuthorizationService")
public class UserAuthorizationService {

    public boolean isOwner(
            Long userId,
            Authentication authentication
    ) {
        if (!(authentication instanceof JwtAuthenticationToken jwtAuthenticationToken)) {
            return false;
        }

        Number authenticatedUserId =
                jwtAuthenticationToken.getToken()
                        .getClaim("userId");

        if (authenticatedUserId == null) {
            return false;
        }

        return userId.equals(authenticatedUserId.longValue());
    }
}