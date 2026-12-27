package com.raisetimeline.backend.logging;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("ログ出力とヘルスチェック（結合）")
class LoggingIntegrationTest {

    @Autowired MockMvc mockMvc;

    private final Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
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
        root.addAppender(appender);
    }

    @AfterEach
    void detach() {
        root.detachAppender(appender);
    }

    /** ログ全件を、メッセージ・項目・MDC・例外をまとめた文字列にする。 */
    private String dump() {
        return appender.list.stream()
                .map(e -> e.getFormattedMessage() + " " + e.getKeyValuePairs() + " " + e.getMDCPropertyMap()
                        + " " + (e.getThrowableProxy() == null ? "" : ThrowableProxyUtil.asString(e.getThrowableProxy())))
                .collect(Collectors.joining("\n"));
    }

    private String postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    @DisplayName("認証の各イベントを記録し、パスワード・メール・トークンは出さない")
    void authEventsWithoutSecrets() throws Exception {
        String res = postJson("/api/auth/register",
                "{\"username\":\"loguser\",\"displayName\":\"x\",\"email\":\"secret@example.com\",\"password\":\"Passw0rd-secret\"}");
        String access = JsonPath.read(res, "$.accessToken");
        String refresh = JsonPath.read(res, "$.refreshToken");
        postJson("/api/auth/login", "{\"email\":\"secret@example.com\",\"password\":\"Passw0rd-secret\"}");
        postJson("/api/auth/login", "{\"email\":\"secret@example.com\",\"password\":\"Wrong-secret\"}");
        postJson("/api/auth/refresh", "{\"refreshToken\":\"no-such-token\"}");
        postJson("/api/auth/logout", "{\"refreshToken\":\"" + refresh + "\"}");
        mockMvc.perform(get("/api/posts").header("Authorization", "Bearer " + access)).andExpect(status().isOk());
        mockMvc.perform(get("/api/posts").header("Authorization", "Bearer broken-token"))
                .andExpect(status().isUnauthorized());

        assertThat(dump())
                .contains("auth.register.succeeded", "auth.login.succeeded", "auth.login.failed", "bad_password",
                        "auth.refresh.failed", "auth.logout.succeeded", "auth.token.rejected",
                        "http.request.completed", "userId=")
                .doesNotContain("Passw0rd-secret", "Wrong-secret", "secret@example.com", "broken-token",
                        "no-such-token", access, refresh);
    }

    @Test
    @DisplayName("未対応のメソッドは 500 ではなく 405")
    void methodNotAllowed() throws Exception {
        mockMvc.perform(get("/api/auth/login")).andExpect(status().isMethodNotAllowed());

        assertThat(dump()).doesNotContain("app.error.unhandled");
    }

    @Test
    @DisplayName("未対応の Content-Type は 415")
    void unsupportedMediaType() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.TEXT_PLAIN).content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    @DisplayName("liveness と readiness は認証なしで確認でき、他の actuator は公開しない")
    void health() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isUnauthorized());
    }
}
