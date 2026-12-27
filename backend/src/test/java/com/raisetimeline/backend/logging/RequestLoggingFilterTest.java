package com.raisetimeline.backend.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("RequestLoggingFilter")
class RequestLoggingFilterTest {

    private final RequestLoggingFilter filter = new RequestLoggingFilter();
    private final Logger logger = (Logger) LoggerFactory.getLogger(RequestLoggingFilter.class);
    private final ListAppender<ILoggingEvent> appender = new ListAppender<>() {
        @Override
        protected void append(ILoggingEvent event) {
            event.getMDCPropertyMap(); // MDC が消される前に取り込む
            super.append(event);
        }
    };

    @BeforeEach
    void attach() {
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void detach() {
        logger.detachAppender(appender);
    }

    private Map<String, Object> fields() {
        return appender.list.getFirst().getKeyValuePairs().stream()
                .collect(Collectors.toMap(p -> p.key, p -> p.value));
    }

    @Test
    @DisplayName("正しい X-Request-Id は引き継ぎ、実パスは出さず、終了後に MDC を消す")
    void keepsValidRequestId() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/users/alice");
        request.addHeader("X-Request-Id", "abcdef12-3456");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("X-Request-Id")).isEqualTo("abcdef12-3456");
        assertThat(appender.list.getFirst().getMDCPropertyMap()).containsEntry("requestId", "abcdef12-3456");
        assertThat(fields()).containsEntry("route", "unmatched").containsEntry("status", 200);
        assertThat(fields().values()).doesNotContain("/api/users/alice");
        assertThat(MDC.get("requestId")).isNull();
    }

    @Test
    @DisplayName("不正な X-Request-Id は作り直す")
    void replacesInvalidRequestId() throws Exception {
        var request = new MockHttpServletRequest("GET", "/api/posts");
        request.addHeader("X-Request-Id", "bad id\n{}");
        var response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertThat(response.getHeader("X-Request-Id")).matches("[0-9a-f]{32}");
    }

    @Test
    @DisplayName("例外が抜けた場合は status=500 として記録する")
    void logsFailure() {
        assertThatThrownBy(() -> filter.doFilter(new MockHttpServletRequest("GET", "/api/posts"),
                new MockHttpServletResponse(), (req, res) -> {
                    throw new IllegalStateException("boom");
                })).isInstanceOf(IllegalStateException.class);

        assertThat(fields()).containsEntry("status", 500);
    }
}
