package com.example.ecommerce_backend.security;

import com.example.ecommerce_backend.entity.User;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;

import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    private SecretKey getSigningKey() {

        if (secret == null
                || secret.isBlank()) {

            throw new IllegalStateException(
                    "JWT secret is not configured");
        }

        byte[] keyBytes =
                secret.getBytes(StandardCharsets.UTF_8);

        /*
         * HS256 requires a secret key of at least
         * 256 bits (32 bytes).
         */
        if (keyBytes.length < 32) {

            throw new IllegalStateException(
                    "JWT secret must be at least 32 bytes long");
        }

        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null");
        }

        if (user.getEmail() == null
                || user.getEmail().isBlank()) {

            throw new IllegalArgumentException(
                    "User email is required for JWT");
        }

        if (user.getId() == null
                || user.getId() < 1) {

            throw new IllegalArgumentException(
                    "User id is required for JWT");
        }

        if (user.getRole() == null) {

            throw new IllegalArgumentException(
                    "User role is required for JWT");
        }

        if (expiration <= 0) {

            throw new IllegalStateException(
                    "JWT expiration must be greater than zero");
        }

        Date issuedAt = new Date();

        Date expirationDate =
                new Date(
                        issuedAt.getTime()
                                + expiration);

        return Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("role", user.getRole().name())
                .issuedAt(issuedAt)
                .expiration(expirationDate)
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token) {

        validateTokenInput(token);

        return extractAllClaims(token)
                .getSubject();
    }

    public Long extractUserId(String token) {

        validateTokenInput(token);

        return extractAllClaims(token)
                .get("userId", Long.class);
    }

    public String extractRole(String token) {

        validateTokenInput(token);

        return extractAllClaims(token)
                .get("role", String.class);
    }

    public boolean isTokenValid(
            String token,
            String username) {

        if (username == null
                || username.isBlank()) {

            return false;
        }

        try {

            Claims claims =
                    extractAllClaims(token);

            String extractedUsername =
                    claims.getSubject();

            Date expirationDate =
                    claims.getExpiration();

            if (extractedUsername == null
                    || expirationDate == null) {

                return false;
            }

            return extractedUsername.equals(username)
                    && expirationDate.after(new Date());

        } catch (Exception e) {

            return false;
        }
    }

    private Claims extractAllClaims(String token) {

        validateTokenInput(token);

        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private void validateTokenInput(String token) {

        if (token == null
                || token.isBlank()) {

            throw new IllegalArgumentException(
                    "JWT token cannot be null or empty");
        }
    }
}