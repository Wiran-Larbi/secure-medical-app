package com.microservices.app.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class MdcRequestFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(MdcRequestFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String requestId = UUID.randomUUID().toString();

            String ip = getClientIp(request);

            MDC.put("requestId", requestId);
            MDC.put("ip",        ip);
            MDC.put("method",    request.getMethod());
            MDC.put("path",      request.getRequestURI());

            // userId is empty here — gets filled in by enrichMdcWithUser()
            // once the JWT filter has run and authenticated the request
            MDC.put("userId", "anonymous");

            response.setHeader("X-Request-Id", requestId);

            logger.debug("Incoming request");
            filterChain.doFilter(request, response);
            logger.debug("Request completed with status {}", response.getStatus());

        } finally {
            MDC.clear();
        }
    }

    // Call this from your AuthTokenFilter after JWT validation succeeds
    public static void enrichMdcWithUser(String userId, String roles) {
        MDC.put("userId", userId);
        MDC.put("roles",  roles);
    }

    private String getClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            // X-Forwarded-For can be a comma-separated list — take the first (original client)
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp;
        }
        return request.getRemoteAddr();
    }
}