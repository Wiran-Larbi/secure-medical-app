package com.microservices.app.security.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TokenBlacklistServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private TokenBlacklistService tokenBlacklistService;

    @BeforeEach
    void setUp() {
        tokenBlacklistService = new TokenBlacklistService(redisTemplate);
    }

    @Test
    void blacklistStoresJtiWithTtlWhenTtlIsPositive() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        tokenBlacklistService.blacklist("jti-123", 60L);

        verify(valueOperations).set("blacklist:jti-123", "revoked", 60L, TimeUnit.SECONDS);
    }

    @Test
    void blacklistDoesNothingWhenTtlIsZeroOrNegative() {
        tokenBlacklistService.blacklist("jti-123", 0L);

        verify(redisTemplate, never()).opsForValue();
    }

    @Test
    void isBlacklistedReturnsTrueWhenRedisKeyExists() {
        when(redisTemplate.hasKey("blacklist:jti-123")).thenReturn(true);

        boolean blacklisted = tokenBlacklistService.isBlacklisted("jti-123");

        assertThat(blacklisted).isTrue();
    }

    @Test
    void isBlacklistedReturnsFalseWhenRedisKeyDoesNotExist() {
        when(redisTemplate.hasKey("blacklist:jti-123")).thenReturn(false);

        boolean blacklisted = tokenBlacklistService.isBlacklisted("jti-123");

        assertThat(blacklisted).isFalse();
    }
}
