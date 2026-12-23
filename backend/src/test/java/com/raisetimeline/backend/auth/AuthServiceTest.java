package com.raisetimeline.backend.auth;

import com.raisetimeline.backend.auth.dto.AuthResponse;
import com.raisetimeline.backend.auth.dto.LoginRequest;
import com.raisetimeline.backend.auth.dto.RegisterRequest;
import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.auth.token.RefreshToken;
import com.raisetimeline.backend.auth.token.RefreshTokenService;
import com.raisetimeline.backend.exception.EmailAlreadyExistsException;
import com.raisetimeline.backend.exception.InvalidRefreshTokenException;
import com.raisetimeline.backend.exception.UsernameAlreadyExistsException;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService")
class AuthServiceTest {

    @Mock UserMapper userMapper;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtUtil jwtUtil;
    @Mock RefreshTokenService refreshTokenService;
    @InjectMocks AuthService authService;

    private RegisterRequest registerRequest() {
        RegisterRequest r = new RegisterRequest();
        r.setUsername("taro");
        r.setEmail("taro@example.com");
        r.setPassword("password123");
        r.setDisplayName("太郎");
        return r;
    }

    private User user() {
        User u = new User();
        u.setId(1L);
        u.setUsername("taro");
        u.setEmail("taro@example.com");
        u.setPasswordHash("hashed");
        u.setDisplayName("太郎");
        return u;
    }

    @Test
    @DisplayName("register: パスワードをハッシュ化して保存し、トークン付きのレスポンスを返す")
    void registerSuccess() {
        when(userMapper.findByUsername("taro")).thenReturn(Optional.empty());
        when(userMapper.findByEmail("taro@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        doAnswer(inv -> {
            ((User) inv.getArgument(0)).setId(10L);
            return null;
        }).when(userMapper).insert(any(User.class));
        when(jwtUtil.generateToken(10L, "taro")).thenReturn("access");
        when(refreshTokenService.create(10L)).thenReturn("refresh");

        AuthResponse res = authService.register(registerRequest());

        assertThat(res).isEqualTo(new AuthResponse("access", "refresh", 10L, "taro", "太郎"));
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed");
        assertThat(captor.getValue().getEmail()).isEqualTo("taro@example.com");
    }

    @Test
    @DisplayName("register: username 重複なら UsernameAlreadyExistsException、保存しない")
    void registerDuplicateUsername() {
        when(userMapper.findByUsername("taro")).thenReturn(Optional.of(user()));

        assertThatThrownBy(() -> authService.register(registerRequest()))
                .isInstanceOf(UsernameAlreadyExistsException.class);
        verify(userMapper, never()).insert(any());
    }

    @Test
    @DisplayName("register: email 重複なら EmailAlreadyExistsException、保存しない")
    void registerDuplicateEmail() {
        when(userMapper.findByUsername("taro")).thenReturn(Optional.empty());
        when(userMapper.findByEmail("taro@example.com")).thenReturn(Optional.of(user()));

        assertThatThrownBy(() -> authService.register(registerRequest()))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(userMapper, never()).insert(any());
    }

    @Test
    @DisplayName("login: 正しい資格情報ならトークンを発行する")
    void loginSuccess() {
        LoginRequest req = new LoginRequest();
        req.setEmail("taro@example.com");
        req.setPassword("password123");
        when(userMapper.findByEmail("taro@example.com")).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(jwtUtil.generateToken(1L, "taro")).thenReturn("access");
        when(refreshTokenService.create(1L)).thenReturn("refresh");

        AuthResponse res = authService.login(req);

        assertThat(res.getAccessToken()).isEqualTo("access");
        assertThat(res.getRefreshToken()).isEqualTo("refresh");
        assertThat(res.getUserId()).isEqualTo(1L);
    }

    @Test
    @DisplayName("login: 未登録メールは BadCredentialsException（ユーザーの存在有無を漏らさない同一メッセージ）")
    void loginUnknownEmail() {
        LoginRequest req = new LoginRequest();
        req.setEmail("nobody@example.com");
        req.setPassword("x");
        when(userMapper.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("メールアドレスまたはパスワードが正しくありません");
        verifyNoInteractions(jwtUtil, refreshTokenService);
    }

    @Test
    @DisplayName("login: パスワード不一致は同じメッセージの BadCredentialsException、トークンは発行しない")
    void loginWrongPassword() {
        LoginRequest req = new LoginRequest();
        req.setEmail("taro@example.com");
        req.setPassword("wrong");
        when(userMapper.findByEmail("taro@example.com")).thenReturn(Optional.of(user()));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("メールアドレスまたはパスワードが正しくありません");
        verifyNoInteractions(jwtUtil, refreshTokenService);
    }

    @Test
    @DisplayName("refresh: 有効なトークンをローテーションして新しいトークンの組を返す")
    void refreshSuccess() {
        RefreshToken rt = new RefreshToken();
        rt.setUserId(1L);
        when(refreshTokenService.validate("old")).thenReturn(rt);
        when(userMapper.findById(1L)).thenReturn(Optional.of(user()));
        when(refreshTokenService.rotate("old")).thenReturn("new-refresh");
        when(jwtUtil.generateToken(1L, "taro")).thenReturn("new-access");

        AuthResponse res = authService.refresh("old");

        assertThat(res.getAccessToken()).isEqualTo("new-access");
        assertThat(res.getRefreshToken()).isEqualTo("new-refresh");
    }

    @Test
    @DisplayName("refresh: 無効なトークンは例外をそのまま伝え、ローテーションしない")
    void refreshInvalidToken() {
        when(refreshTokenService.validate("bad")).thenThrow(new InvalidRefreshTokenException());

        assertThatThrownBy(() -> authService.refresh("bad")).isInstanceOf(InvalidRefreshTokenException.class);
        verify(refreshTokenService, never()).rotate(any());
    }

    @Test
    @DisplayName("refresh: トークンのユーザーが存在しなければ BadCredentialsException")
    void refreshUserMissing() {
        RefreshToken rt = new RefreshToken();
        rt.setUserId(99L);
        when(refreshTokenService.validate("t")).thenReturn(rt);
        when(userMapper.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh("t")).isInstanceOf(BadCredentialsException.class);
        verify(refreshTokenService, never()).rotate(any());
    }

    @Test
    @DisplayName("logout: リフレッシュトークンを削除する")
    void logout() {
        authService.logout("t");

        verify(refreshTokenService).deleteByToken("t");
    }
}
