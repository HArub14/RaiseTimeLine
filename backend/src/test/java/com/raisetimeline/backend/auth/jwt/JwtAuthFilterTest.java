package com.raisetimeline.backend.auth.jwt;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@DisplayName("JwtAuthFilter")
class JwtAuthFilterTest {

    private final JwtUtil jwtUtil = new JwtUtil("filter-test-secret-key-filter-test-secret-key-01234", 60_000);
    private final JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
    private final FilterChain chain = mock(FilterChain.class);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpServletRequest request(String path, String authorization) {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", path);
        req.setServletPath(path);
        if (authorization != null) {
            req.addHeader("Authorization", authorization);
        }
        return req;
    }

    @Test
    @DisplayName("有効な Bearer トークンなら認証情報（userId）を設定してチェーンを続行する")
    void validToken() throws Exception {
        String token = jwtUtil.generateToken(5L, "taro");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(request("/api/posts", "Bearer " + token), res, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal()).isEqualTo("5");
        assertThat(res.getStatus()).isEqualTo(200);
        verify(chain).doFilter(any(), any());
    }

    @Test
    @DisplayName("無効なトークンなら 401 を返し、チェーンを続行しない")
    void invalidToken() throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(request("/api/posts", "Bearer invalid"), res, chain);

        assertThat(res.getStatus()).isEqualTo(401);
        assertThat(res.getContentAsString()).contains("\"status\":401");
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    @DisplayName("Authorization ヘッダーがなければ未認証のままチェーンを続行する")
    void noHeader() throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(request("/api/posts", null), res, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(any(), any());
    }

    @Test
    @DisplayName("Bearer 以外のスキームは無視して未認証のままチェーンを続行する")
    void nonBearerScheme() throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(request("/api/posts", "Basic abc"), res, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(res.getStatus()).isEqualTo(200);
        verify(chain).doFilter(any(), any());
    }

    @Test
    @DisplayName("/api/auth/ 配下はフィルタ対象外（無効なトークンが付いていても 401 にならない）")
    void authPathIsSkipped() throws Exception {
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(request("/api/auth/login", "Bearer invalid"), res, chain);

        assertThat(res.getStatus()).isEqualTo(200);
        verify(chain).doFilter(any(), any());
    }
}
