package com.raisetimeline.backend.auth.jwt;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/**
 * Authorization ヘッダーの形式・トークンの状態を同値分割で網羅する（エラー推測）。
 * 期待値: 認証されるのは「正しい署名・期限内の Bearer トークン」だけ。
 */
@org.junit.jupiter.api.TestInstance(org.junit.jupiter.api.TestInstance.Lifecycle.PER_CLASS)
@DisplayName("JwtAuthFilter: Authorization ヘッダーのバリエーション")
class AuthorizationHeaderTest {

    private static final String SECRET = "filter-test-secret-key-filter-test-secret-key-01234";
    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);
    private final JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private String validToken() {
        return jwtUtil.generateToken(5L, "taro");
    }

    private String tamperedToken() {
        String t = validToken();
        // 署名部分の末尾を書き換える
        char last = t.charAt(t.length() - 1);
        return t.substring(0, t.length() - 1) + (last == 'A' ? 'B' : 'A');
    }

    private String payloadTamperedToken() {
        String[] parts = validToken().split("\\.");
        String otherPayload = new JwtUtil(SECRET, 60_000).generateToken(999L, "admin").split("\\.")[1];
        return parts[0] + "." + otherPayload + "." + parts[2];
    }

    private String otherKeyToken() {
        return new JwtUtil("another-secret-key-another-secret-key-another-key-99", 60_000).generateToken(5L, "taro");
    }

    private String expiredToken() {
        return new JwtUtil(SECRET, -1_000).generateToken(5L, "taro");
    }

    private record Case(String name, String header, boolean rejectedWith401, boolean authenticated) {
        @Override
        public String toString() {
            return name;
        }
    }

    Stream<Arguments> cases() {
        return Stream.of(
                new Case("正しい Bearer トークン", "Bearer " + validToken(), false, true),
                // ヘッダー形式が不正 → トークンとして扱わず、未認証のままチェーンへ（最終的に Security が 401 にする）
                new Case("ヘッダーなし", null, false, false),
                new Case("空のヘッダー", "", false, false),
                new Case("Bearer のみ（スペースなし）", "Bearer", false, false),
                new Case("小文字の bearer", "bearer " + validToken(), false, false),
                new Case("Basic スキーム", "Basic dGFybzpwYXNz", false, false),
                new Case("スキームなしのトークン", validToken(), false, false),
                // トークン自体が不正 → フィルタが 401 を返す
                new Case("Bearer の後が空", "Bearer ", false, false),
                new Case("ランダム文字列", "Bearer not-a-jwt", true, false),
                new Case("署名を改ざん", "Bearer " + tamperedToken(), true, false),
                new Case("ペイロードを改ざん（userId の書き換え）", "Bearer " + payloadTamperedToken(), true, false),
                new Case("別の鍵で署名されたトークン", "Bearer " + otherKeyToken(), true, false),
                new Case("期限切れトークン", "Bearer " + expiredToken(), true, false)
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void headerVariants(Case c) throws Exception {
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/posts");
        req.setServletPath("/api/posts");
        if (c.header() != null) {
            req.addHeader("Authorization", c.header());
        }
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, chain);

        boolean authenticated = SecurityContextHolder.getContext().getAuthentication() != null;
        assertThat(authenticated).as("認証されたか").isEqualTo(c.authenticated());
        if (c.rejectedWith401()) {
            assertThat(res.getStatus()).isEqualTo(401);
            verify(chain, never()).doFilter(any(), any());
        } else {
            assertThat(res.getStatus()).isEqualTo(200);
            verify(chain).doFilter(any(), any());
        }
    }
}
