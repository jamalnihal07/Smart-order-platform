package com.smartorderlogistics.userservice.security;

import com.smartorderlogistics.userservice.entity.Role;
import com.smartorderlogistics.userservice.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class JwtService {

    private final SecretKey secretKey;
    private final long expiration;
    private final String issuer;

    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expiration,
            @Value("${jwt.issuer}") String issuer
    ) {
        this.secretKey = Keys.hmacShaKeyFor(
                secret.getBytes(StandardCharsets.UTF_8)
        );
        this.expiration = expiration;
        this.issuer = issuer;
    }

    public String generateToken(User user) {

        Instant now = Instant.now();
        Instant expirationTime = now.plusMillis(expiration);

        List<String> roles = user.getRoles()
                .stream()
                .map(Role::getName)
                .map(Enum::name)
                .collect(Collectors.toList());

        return Jwts.builder()
                .subject(user.getEmail())
                .issuer(issuer)
                .issuedAt(Date.from(now))
                .expiration(Date.from(expirationTime))
                .claim("userId", user.getId())
                .claim("roles", roles)
                .signWith(secretKey)
                .compact();
    }

    public Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token) {
        return extractClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, User user) {
        try {
            Claims claims = extractClaims(token);

            String username = claims.getSubject();

            return username.equals(user.getEmail())
                    && !isTokenExpired(claims);

        } catch (Exception ex) {
            return false;
        }
    }

    public long getExpiration() {
        return expiration;
    }

    private boolean isTokenExpired(Claims claims) {
        Date expirationDate = claims.getExpiration();

        return expirationDate.before(new Date());
    }
}