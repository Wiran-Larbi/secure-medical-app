package com.microservices.app.config;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.ConsoleAppender;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.TimeBasedRollingPolicy;
import com.microservices.app.logging.MaskingLogstashEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;

public class LoggingConfig implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        String profile = applicationContext.getEnvironment()
                .getProperty("spring.profiles.active", "dev");

        LoggerContext ctx = (LoggerContext) LoggerFactory.getILoggerFactory();
        ctx.reset();

        if ("prod".equals(profile)) {
            configureProd(ctx);
        } else {
            configureDev(ctx);
        }
    }

    // DEV — human-readable console output
    private void configureDev(LoggerContext ctx) {
        ConsoleAppender<ILoggingEvent> console = new ConsoleAppender<>();
        console.setContext(ctx);
        console.setName("CONSOLE");

        PatternLayoutEncoder encoder = new PatternLayoutEncoder();
        encoder.setContext(ctx);
        encoder.setPattern(
                "%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} " +
                        "[reqId=%X{requestId} user=%X{userId} ip=%X{ip}] - %msg%n"
        );
        encoder.start();

        console.setEncoder(encoder);
        console.start();

        // Security audit — separate file even in dev so you can inspect it
        RollingFileAppender<ILoggingEvent> auditAppender =
                buildJsonFileAppender(ctx, "SECURITY_AUDIT", "logs/security-audit.log");

        // Root logger — INFO in dev, console only
        ctx.getLogger(Logger.ROOT_LOGGER_NAME).setLevel(Level.INFO);
        ctx.getLogger(Logger.ROOT_LOGGER_NAME).addAppender(console);

        // Your app package — DEBUG in dev
        ctx.getLogger("com.microservices.app").setLevel(Level.DEBUG);

        // Security audit logger — always INFO, goes to its own file
        ch.qos.logback.classic.Logger auditLogger = ctx.getLogger("SECURITY_AUDIT");
        auditLogger.setLevel(Level.INFO);
        auditLogger.setAdditive(false); // don't propagate to root
        auditLogger.addAppender(auditAppender);

        // Suppress noisy Spring internals in dev
        ctx.getLogger("org.springframework.security").setLevel(Level.WARN);
        ctx.getLogger("org.hibernate").setLevel(Level.WARN);
    }

    // PROD — JSON structured output for log aggregators (ELK, Datadog, etc.)
    private void configureProd(LoggerContext ctx) {
        RollingFileAppender<ILoggingEvent> appAppender =
                buildJsonFileAppender(ctx, "APP", "logs/app.log");
        RollingFileAppender<ILoggingEvent> auditAppender =
                buildJsonFileAppender(ctx, "SECURITY_AUDIT", "logs/security-audit.log");

        // Root logger — WARN in prod, JSON file
        ctx.getLogger(Logger.ROOT_LOGGER_NAME).setLevel(Level.WARN);
        ctx.getLogger(Logger.ROOT_LOGGER_NAME).addAppender(appAppender);

        // Your app package — INFO in prod
        ctx.getLogger("com.microservices.app").setLevel(Level.INFO);

        // Security audit — INFO, separate file, never propagates to root
        ch.qos.logback.classic.Logger auditLogger = ctx.getLogger("SECURITY_AUDIT");
        auditLogger.setLevel(Level.INFO);
        auditLogger.setAdditive(false);
        auditLogger.addAppender(auditAppender);
    }

    // Builds a daily rolling JSON file appender with 30-day retention
    private RollingFileAppender<ILoggingEvent> buildJsonFileAppender(
            LoggerContext ctx, String name, String filePath) {

        RollingFileAppender<ILoggingEvent> appender = new RollingFileAppender<>();
        appender.setContext(ctx);
        appender.setName(name);
        appender.setFile(filePath);

        TimeBasedRollingPolicy<ILoggingEvent> rolling = new TimeBasedRollingPolicy<>();
        rolling.setContext(ctx);
        rolling.setParent(appender);
        rolling.setFileNamePattern(filePath + ".%d{yyyy-MM-dd}");
        rolling.setMaxHistory(30);
        rolling.start();

        MaskingLogstashEncoder encoder = new MaskingLogstashEncoder();
        encoder.setContext(ctx);
        // Include MDC fields automatically in every JSON log line
        encoder.start();

        appender.setRollingPolicy(rolling);
        appender.setEncoder(encoder);
        appender.start();

        return appender;
    }
}