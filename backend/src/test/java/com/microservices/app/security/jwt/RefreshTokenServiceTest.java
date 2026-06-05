package com.microservices.app.security.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RedisTemplate<String, String> redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private JwtUtils jwtUtils;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(redisTemplate, jwtUtils);
        ReflectionTestUtils.setField(refreshTokenService, "refreshExpirationMs", 604800000L);
    }

    @Test
    void storeSavesRefreshTokenJtiWithConfiguredTtl() {
        when(jwtUtils.getJtiFromToken("refresh-token")).thenReturn("jti-123");
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        refreshTokenService.store("alice", "refresh-token");

        verify(valueOperations).set("refresh:jti-123", "alice", 604800000L, TimeUnit.MILLISECONDS);
    }

    @Test
    void validateReturnsFalseWhenJwtIsInvalid() {
        when(jwtUtils.validateJwtToken("refresh-token")).thenReturn(false);

        boolean valid = refreshTokenService.validate("refresh-token");

        assertThat(valid).isFalse();
        verify(redisTemplate, never()).hasKey("refresh:jti-123");
    }

    @Test
    void validateReturnsTrueWhenJwtIsValidAndJtiExistsInRedis() {
        when(jwtUtils.validateJwtToken("refresh-token")).thenReturn(true);
        when(jwtUtils.getJtiFromToken("refresh-token")).thenReturn("jti-123");
        when(redisTemplate.hasKey("refresh:jti-123")).thenReturn(true);

        boolean valid = refreshTokenService.validate("refresh-token");

        assertThat(valid).isTrue();
    }

    @Test
    void deleteRemovesRefreshTokenJti() {
        when(jwtUtils.getJtiFromToken("refresh-token")).thenReturn("jti-123");

        refreshTokenService.delete("refresh-token");

        verify(redisTemplate).delete("refresh:jti-123");
    }

    @Test
    void deleteAllForUserOnlyDeletesKeysStoredForThatUser() {
        when(redisTemplate.keys("refresh:*")).thenReturn(Set.of("refresh:one", "refresh:two", "refresh:three"));
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("refresh:one")).thenReturn("alice");
        when(valueOperations.get("refresh:two")).thenReturn("bob");
        when(valueOperations.get("refresh:three")).thenReturn("alice");

        refreshTokenService.deleteAllForUser("alice");

        verify(redisTemplate).delete("refresh:one");
        verify(redisTemplate).delete("refresh:three");
        verify(redisTemplate, never()).delete("refresh:two");
    }
}
