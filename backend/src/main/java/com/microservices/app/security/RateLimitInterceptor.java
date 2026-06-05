package com.microservices.app.security;

import com.microservices.app.logging.SecurityAuditLogger;
import com.microservices.app.security.services.impl.RateLimitServiceImpl;
import io.github.bucket4j.Bucket;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(RateLimitInterceptor.class);
    private static final long LOW_TOKENS_THRESHOLD = 10; // 10% of 100 capacity

    private final RateLimitServiceImpl rateLimitService;
    private final SecurityAuditLogger auditLogger;

    public RateLimitInterceptor(RateLimitServiceImpl rateLimitService, 
                                SecurityAuditLogger auditLogger) {
        this.rateLimitService = rateLimitService;
        this.auditLogger = auditLogger;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String apiKey = request.getHeader("X-Forwarded-For");
        String key = (apiKey != null) ? apiKey : request.getRemoteAddr();
        String endpoint = request.getRequestURI();
        String method = request.getMethod();

        logger.debug("Rate limit check for key: {}, endpoint: {} {}", key, method, endpoint);

        Bucket bucket = rateLimitService.resolveBucket(key);
        long availableTokens = bucket.getAvailableTokens();

        logger.trace("Available tokens for key {}: {}", key, availableTokens);

        if (bucket.tryConsume(1)) {
            long remainingTokens = bucket.getAvailableTokens();
            
            // Add remaining tokens to response headers for client visibility
            response.addHeader("X-Rate-Limit-Remaining", String.valueOf(remainingTokens));
            
            // Warn when approaching rate limit threshold
            if (remainingTokens <= LOW_TOKENS_THRESHOLD && remainingTokens > 0) {
                logger.info("Rate limit threshold warning: key={}, remaining={}, endpoint={} {}", 
                           key, remainingTokens, method, endpoint);
            }
            
            logger.debug("Rate limit check passed: key={}, remaining={}", key, remainingTokens);
            return true;
        } else {
            // Rate limit exceeded
            logger.warn("Rate limit exceeded: key={}, endpoint={} {}, availableTokens={}", 
                       key, method, endpoint, availableTokens);
            
            // Log to security audit
            auditLogger.logSuspiciousActivity(
                String.format("Rate limit exceeded for %s on %s %s", key, method, endpoint),
                key
            );
            
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.addHeader("X-Rate-Limit-Remaining", "0");
            response.addHeader("Retry-After", "60"); // Retry after 60 seconds
            response.getWriter().write("Too many requests. Please try again later.");
            
            return false;
        }
    }
}