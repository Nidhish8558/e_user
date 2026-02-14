package com.ecommerce.users.Service.Impl;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;

@Service
public class AuthenticationGenerationService {


    private final SecretKey key;
    private final String issuer;
    private final long accessTtlMin;
    private final long refreshTtlDays;


    public AuthenticationGenerationService(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.issuer}") String issuer,
            @Value("${security.jwt.access-ttl-min}") long accessTtlMin,
            @Value("${security.jwt.refresh-ttl-days}") long refreshTtlDays
    ) {
        // If your secret is base64, decode it; else keep as bytes. Keeping simple:
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.issuer = issuer;
        this.accessTtlMin = accessTtlMin;
        this.refreshTtlDays = refreshTtlDays;
    }


    public String generateAccessToken(Long userId, String email, String role, String userName) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(accessTtlMin * 60);

        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .claims(Map.of(
                        "email", email,
                        "role", role,
                        "userName", userName,
                        "typ", "access"
                ))
                .signWith(key)
                .compact();
    }


    public String generateRefreshToken(Long userId) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(refreshTtlDays * 12 * 60 * 60);

        return Jwts.builder()
                .issuer(issuer)
                .subject(String.valueOf(userId))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .claims(Map.of("typ", "refresh"))
                .signWith(key)
                .compact();
    }
}
