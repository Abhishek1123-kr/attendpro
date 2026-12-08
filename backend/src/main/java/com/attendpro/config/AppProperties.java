package com.attendpro.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "attendpro")
public record AppProperties(
    Jwt jwt,
    Demo demo,
    InstitutionDefaults institution,
    Cors cors
) {
    public record Jwt(String secret, long accessExpirationMs, long refreshExpirationMs) {}
    public record Demo(boolean enabled, String defaultPassword) {}
    public record InstitutionDefaults(
        String defaultName,
        String defaultTimezone,
        String lockTime,
        double minAttendancePercent,
        String barcodeRegex
    ) {}
    public record Cors(String allowedOrigins) {}
}
