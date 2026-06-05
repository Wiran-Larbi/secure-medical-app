package com.microservices.app.security;

import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.redis.lettuce.Bucket4jLettuce;
import io.github.bucket4j.redis.lettuce.cas.LettuceBasedProxyManager;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import io.lettuce.core.codec.ByteArrayCodec;
import io.lettuce.core.codec.RedisCodec;
import io.lettuce.core.codec.StringCodec;
import io.lettuce.core.RedisURI;
import org.springframework.core.env.Environment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class RateLimitConfig {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitConfig.class);

    // 1. Define a standard RedisClient bean
    @Bean(destroyMethod = "shutdown")
public RedisClient redisClient(Environment environment) {
    String redisHost = environment.getProperty("spring.data.redis.host", "localhost");
    int redisPort = environment.getProperty("spring.data.redis.port", Integer.class, 6379);
    Duration redisTimeout = environment.getProperty(
            "spring.data.redis.timeout",
            Duration.class,
            Duration.ofMillis(2000)
    );

    logger.info("Initializing Redis client for rate limiting at {}:{}", redisHost, redisPort);

    try {
        RedisURI redisUri = RedisURI.builder()
                .withHost(redisHost)
                .withPort(redisPort)
                .withTimeout(redisTimeout)
                .build();

        RedisClient client = RedisClient.create(redisUri);
        logger.info("Redis client initialized successfully");
        return client;
    } catch (Exception e) {
        logger.error("Failed to initialize Redis client: {}", e.getMessage(), e);
        throw e;
    }
}
    
    // 2. Create the specific connection Bucket4j needs
    @Bean(destroyMethod = "close")
    public StatefulRedisConnection<String, byte[]> bucket4jConnection(RedisClient redisClient) {
        logger.info("Creating Bucket4j Redis connection");
        try {
            StatefulRedisConnection<String, byte[]> connection = 
                redisClient.connect(RedisCodec.of(StringCodec.UTF8, ByteArrayCodec.INSTANCE));
            logger.info("Bucket4j Redis connection established successfully");
            return connection;
        } catch (Exception e) {
            logger.error("Failed to create Bucket4j Redis connection: {}", e.getMessage(), e);
            throw e;
        }
    }
    
    // 3. Configure the ProxyManager using the dedicated connection
    @Bean
    public LettuceBasedProxyManager<String> proxyManager(StatefulRedisConnection<String, byte[]> connection) {
        logger.info("Configuring Bucket4j ProxyManager with Redis backend");
        try {
            LettuceBasedProxyManager<String> manager = Bucket4jLettuce
                    .casBasedBuilder(connection)
                    .expirationAfterWrite(ExpirationAfterWriteStrategy
                            .basedOnTimeForRefillingBucketUpToMax(Duration.ofSeconds(10)))
                    .build();
            logger.info("Bucket4j ProxyManager configured successfully with 10s expiration strategy");
            return manager;
        } catch (Exception e) {
            logger.error("Failed to configure Bucket4j ProxyManager: {}", e.getMessage(), e);
            throw e;
        }
    }
}