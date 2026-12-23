package com.raisetimeline.backend.auth;

import com.raisetimeline.backend.auth.dto.AuthResponse;
import com.raisetimeline.backend.exception.EmailAlreadyExistsException;
import com.raisetimeline.backend.exception.InvalidRefreshTokenException;
import com.raisetimeline.backend.exception.UsernameAlreadyExistsException;
import com.raisetimeline.backend.support.ControllerTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@ControllerTest
@DisplayName("AuthController")
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean AuthService authService;

    private static final String VALID_REGISTER = """
            {"username":"taro_1","displayName":"太郎","email":"taro@example.com","password":"password123"}""";

    @Test
    @DisplayName("POST /register: 認証なしで 201 とトークンを返す")
    void register() throws Exception {
        when(authService.register(any())).thenReturn(new AuthResponse("acc", "ref", 1L, "taro_1", "太郎"));

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").value("acc"))
                .andExpect(jsonPath("$.refreshToken").value("ref"))
                .andExpect(jsonPath("$.userId").value(1))
                .andExpect(jsonPath("$.username").value("taro_1"));
    }

    @Test
    @DisplayName("POST /register: 入力不正は 400 でフィールド別のエラーを返し、Service を呼ばない")
    void registerValidation() throws Exception {
        String invalid = """
                {"username":"a!","displayName":"","email":"not-an-email","password":"short"}""";

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").exists())
                .andExpect(jsonPath("$.errors.displayName").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
        verifyNoInteractions(authService);
    }

    @Test
    @DisplayName("POST /register: username の形式（英数字とアンダースコアのみ）を検証する")
    void registerUsernamePattern() throws Exception {
        String body = VALID_REGISTER.replace("taro_1", "太郎 taro");

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username").value("英数字・アンダースコアのみ使用できます"));
    }

    @Test
    @DisplayName("POST /register: username / email 重複は 409")
    void registerConflict() throws Exception {
        when(authService.register(any()))
                .thenThrow(new UsernameAlreadyExistsException())
                .thenThrow(new EmailAlreadyExistsException());

        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTER))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REGISTER))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /register: JSON でないボディは 400")
    void registerMalformedJson() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("リクエストボディの形式が不正です"));
    }

    @Test
    @DisplayName("POST /login: 認証成功で 200 とトークンを返す")
    void login() throws Exception {
        when(authService.login(any())).thenReturn(new AuthResponse("acc", "ref", 1L, "taro", "太郎"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"taro@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("acc"));
    }

    @Test
    @DisplayName("POST /login: 資格情報が誤っていれば 401")
    void loginBadCredentials() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("メールアドレスまたはパスワードが正しくありません"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"taro@example.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("メールアドレスまたはパスワードが正しくありません"));
    }

    @Test
    @DisplayName("POST /login: メール形式が不正・パスワード空は 400")
    void loginValidation() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bad\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    @Test
    @DisplayName("POST /refresh: 新しいトークンの組を返す。無効なトークンは 401、空は 400")
    void refresh() throws Exception {
        when(authService.refresh("old")).thenReturn(new AuthResponse("acc2", "ref2", 1L, "taro", "太郎"));
        when(authService.refresh("bad")).thenThrow(new InvalidRefreshTokenException());

        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"old\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").value("ref2"));
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"bad\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /logout: 204 を返し、リフレッシュトークンを削除する")
    void logout() throws Exception {
        mockMvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"t\"}"))
                .andExpect(status().isNoContent());

        verify(authService).logout("t");
    }
}
