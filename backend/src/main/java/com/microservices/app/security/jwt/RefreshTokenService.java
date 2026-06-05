package com.microservices.app.security.jwt;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
public class RefreshTokenService {

    private static final Logger logger = LoggerFactory.getLogger(RefreshTokenService.class);
    private static final String REFRESH_PREFIX = "refresh:";

    private final RedisTemplate<String, String> redisTemplate;
    private final JwtUtils jwtUtils;

    @Value("${spring.application.jwtRefreshExpirationMs}")
    private long refreshExpirationMs;

    public RefreshTokenService(RedisTemplate<String, String> redisTemplate,
                               JwtUtils jwtUtils) {
        this.redisTemplate = redisTemplate;
        this.jwtUtils = jwtUtils;
    }

    public void store(String username, String refreshToken) {
        String jti = jwtUtils.getJtiFromToken(refreshToken);
        redisTemplate.opsForValue().set(
                REFRESH_PREFIX + jti,
                username,
                refreshExpirationMs,
                TimeUnit.MILLISECONDS
        );
    }

    public boolean validate(String refreshToken) {
        if (!jwtUtils.validateJwtToken(refreshToken)) return false;
        String jti = jwtUtils.getJtiFromToken(refreshToken);
        return Boolean.TRUE.equals(redisTemplate.hasKey(REFRESH_PREFIX + jti));
    }

    public void delete(String refreshToken) {
        String jti = jwtUtils.getJtiFromToken(refreshToken);
        redisTemplate.delete(REFRESH_PREFIX + jti);
    }

    // Called only on refresh token reuse — possible theft
    public void deleteAllForUser(String username) {
        Set<String> keys = redisTemplate.keys(REFRESH_PREFIX + "*");
        if (keys == null) return;
        keys.forEach(key -> {
            String stored = redisTemplate.opsForValue().get(key);
            if (username.equals(stored)) {
                redisTemplate.delete(key);
                logger.warn("SECURITY: session revoked for user={} key={}", username, key);
            }
        });
    }
}