package com.microservices.app.logging;


import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import net.logstash.logback.encoder.LogstashEncoder;

import java.util.regex.Pattern;

public class MaskingLogstashEncoder extends LogstashEncoder {

    private static final Pattern EMAIL =
            Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE =
            Pattern.compile("\\b\\d{10,13}\\b");
    private static final Pattern TOKEN =
            Pattern.compile("Bearer\\s+[A-Za-z0-9\\-_.]+");
    private static final Pattern PASSWORD =
            Pattern.compile("(?i)(\"password\"\\s*:\\s*\")([^\"]+)(\")");

    @Override
    public byte[] encode(ILoggingEvent event) {
        String masked = mask(event.getFormattedMessage());

        LoggingEvent maskedEvent = new LoggingEvent();
        maskedEvent.setMessage(masked);
        maskedEvent.setLevel(event.getLevel());
        maskedEvent.setLoggerName(event.getLoggerName());
        maskedEvent.setTimeStamp(event.getTimeStamp());
        maskedEvent.setMDCPropertyMap(event.getMDCPropertyMap());

        return super.encode(maskedEvent);
    }

    private String mask(String message) {
        if (message == null) return null;
        message = EMAIL.matcher(message).replaceAll("[EMAIL REDACTED]");
        message = PHONE.matcher(message).replaceAll("[PHONE REDACTED]");
        message = TOKEN.matcher(message).replaceAll("Bearer [TOKEN REDACTED]");
        message = PASSWORD.matcher(message).replaceAll("$1[PASSWORD REDACTED]$3");
        return message;
    }
}