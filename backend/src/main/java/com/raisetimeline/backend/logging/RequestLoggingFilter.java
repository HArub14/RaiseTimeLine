package com.raisetimeline.backend.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * リクエスト ID を発行し、リクエストごとに 1 行のアクセスログを出す。
 * 401 も記録できるよう、Spring Security より前に置く。
 * userId は認証後に JwtAuthFilter が MDC へ入れる。
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Request-Id";
    private static final Pattern VALID_ID = Pattern.compile("^[A-Za-z0-9-]{8,64}$");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader(HEADER);
        String requestId = header != null && VALID_ID.matcher(header).matches()
                ? header
                : UUID.randomUUID().toString().replace("-", "");
        MDC.put("requestId", requestId);
        response.setHeader(HEADER, requestId);

        long start = System.nanoTime();
        boolean completed = false;
        try {
            filterChain.doFilter(request, response);
            completed = true;
        } finally {
            // 実パスは username を含むため、ルートのテンプレートを出す
            Object route = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            log.atInfo()
                    .addKeyValue("event", "http.request.completed")
                    .addKeyValue("method", request.getMethod())
                    .addKeyValue("route", route != null ? route.toString() : "unmatched")
                    .addKeyValue("status", completed ? response.getStatus() : 500)
                    .addKeyValue("durationMs", (System.nanoTime() - start) / 1_000_000)
                    .log("request completed");
            MDC.clear();
        }
    }
}
