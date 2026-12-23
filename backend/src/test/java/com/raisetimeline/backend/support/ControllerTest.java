package com.raisetimeline.backend.support;

import com.raisetimeline.backend.auth.jwt.JwtAuthFilter;
import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.config.SecurityConfig;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.lang.annotation.*;

/**
 * Controller テスト用のメタアノテーション（@WebMvcTest と併用する）。
 * <p>
 * 本物の SecurityConfig / JwtAuthFilter / JwtUtil を読み込むので、認証・認可は本番と同じ挙動になる。
 * Service 層は @MockitoBean で差し替える。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtUtil.class, ControllerTestConfig.class})
@ActiveProfiles("test")
public @interface ControllerTest {
}
