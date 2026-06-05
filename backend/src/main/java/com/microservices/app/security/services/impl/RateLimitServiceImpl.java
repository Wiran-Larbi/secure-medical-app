package com.microservices.app.security.services.impl;


import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class RateLimitServiceImpl {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitServiceImpl.class);
    private static final long CAPACITY = 300;
    private static final Duration REFILL_DURATION = Duration.ofMinutes(1);

    private final LettuceBasedProxyManager<String> proxyManager;

    public RateLimitServiceImpl(LettuceBasedProxyManager<String> proxyManager) {
        this.proxyManager = proxyManager;
        logger.info("RateLimitService initialized with capacity: {}, refill: {} per {}", 
                   CAPACITY, CAPACITY, REFILL_DURATION);
    }

    public Bucket resolveBucket(String key) {
        logger.debug("Resolving bucket for key: {}", key);
        
        BucketConfiguration configuration = BucketConfiguration.builder()
                .addLimit(limit -> limit.capacity(CAPACITY).refillGreedy(CAPACITY, REFILL_DURATION))
                .build();

        try {
            Bucket bucket = proxyManager.getProxy(key, () -> configuration);
            logger.trace("Bucket resolved successfully for key: {}", key);
            return bucket;
        } catch (Exception e) {
            logger.error("Failed to resolve bucket for key: {}, error: {}", key, e.getMessage(), e);
            throw e;
        }
    }
}