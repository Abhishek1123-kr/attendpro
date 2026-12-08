package com.attendpro.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final class WindowCounter {
        long windowStartEpochSec;
        int count;
    }

    private final Map<String, WindowCounter> buckets = new ConcurrentHashMap<>();

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        int limit = resolveLimit(path);
        if (limit > 0) {
            String key = resolveClientIp(request) + ":" + path;
            long nowSec = Instant.now().getEpochSecond();
            WindowCounter counter = buckets.computeIfAbsent(key, k -> {
                WindowCounter wc = new WindowCounter();
                wc.windowStartEpochSec = nowSec;
                wc.count = 0;
                return wc;
            });
            boolean allowed;
            synchronized (counter) {
                if (nowSec - counter.windowStartEpochSec >= 60) {
                    counter.windowStartEpochSec = nowSec;
                    counter.count = 0;
                }
                counter.count++;
                allowed = counter.count <= limit;
            }
            if (!allowed) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType("application/json");
                response.getWriter().write("{\"code\":\"RATE_LIMITED\",\"message\":\"Too many requests. Please wait and try again.\"}");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private int resolveLimit(String path) {
        if ("/api/v1/auth/login".equals(path) || "/api/v1/auth/refresh".equals(path)) {
            return 30;
        }
        if ("/api/v1/attendance/scan".equals(path)) {
            return 180;
        }
        return 0;
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
