package com.raisetimeline.backend.auth;

import com.raisetimeline.backend.auth.dto.LoginRequest;
import com.raisetimeline.backend.auth.dto.RegisterRequest;
import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.auth.token.RefreshTokenService;
import com.raisetimeline.backend.exception.EmailAlreadyExistsException;
import com.raisetimeline.backend.exception.UsernameAlreadyExistsException;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

/** 登録・ログインの「条件の組み合わせ」をデシジョンテーブルで網羅する。 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService: デシジョンテーブル")
class AuthServiceDecisionTableTest {

    @Mock UserMapper userMapper;
    @Mock PasswordEncoder passwordEncoder;
    @Mock JwtUtil jwtUtil;
    @Mock RefreshTokenService refreshTokenService;
    @InjectMocks AuthService authService;

    private RegisterRequest register() {
        RegisterRequest r = new RegisterRequest();
        r.setUsername("taro");
        r.setEmail("taro@example.com");
        r.setPassword("password123");
        r.setDisplayName("太郎");
        return r;
    }

    private LoginRequest login(String email, String password) {
        LoginRequest r = new LoginRequest();
        r.setEmail(email);
        r.setPassword(password);
        return r;
    }

    private User existing() {
        User u = new User();
        u.setId(1L);
        u.setUsername("taro");
        u.setPasswordHash("hash");
        return u;
    }

    // 登録: username 重複 × email 重複
    //   (重複, 重複) → username の例外（先に判定）／(重複, なし) → username／(なし, 重複) → email／(なし, なし) → 成功

    @Test
    @DisplayName("register [username 重複 / email 重複] → UsernameAlreadyExists を優先し、保存しない")
    void registerBothDuplicated() {
        when(userMapper.findByUsername("taro")).thenReturn(Optional.of(existing()));

        assertThatThrownBy(() -> authService.register(register())).isInstanceOf(UsernameAlreadyExistsException.class);

        verify(userMapper, never()).insert(any());
        verify(userMapper, never()).findByEmail(any());
    }

    @Test
    @DisplayName("register [username 重複 / email 新規] → UsernameAlreadyExists")
    void registerUsernameOnlyDuplicated() {
        when(userMapper.findByUsername("taro")).thenReturn(Optional.of(existing()));

        assertThatThrownBy(() -> authService.register(register())).isInstanceOf(UsernameAlreadyExistsException.class);
    }

    @Test
    @DisplayName("register [username 新規 / email 重複] → EmailAlreadyExists、パスワードのハッシュ化も保存もしない")
    void registerEmailOnlyDuplicated() {
        when(userMapper.findByUsername("taro")).thenReturn(Optional.empty());
        when(userMapper.findByEmail("taro@example.com")).thenReturn(Optional.of(existing()));

        assertThatThrownBy(() -> authService.register(register())).isInstanceOf(EmailAlreadyExistsException.class);

        verify(passwordEncoder, never()).encode(any());
        verify(userMapper, never()).insert(any());
        verifyNoInteractions(refreshTokenService);
    }

    // ログイン: email が存在 × パスワードが一致

    @Test
    @DisplayName("login [email 不明] と [パスワード不一致] は同じメッセージ（ユーザー有無を推測させない）で、トークンを発行しない")
    void loginFailuresAreIndistinguishable() {
        when(userMapper.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
        when(userMapper.findByEmail("taro@example.com")).thenReturn(Optional.of(existing()));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        String unknownEmail = catchMessage(() -> authService.login(login("nobody@example.com", "x")));
        String wrongPassword = catchMessage(() -> authService.login(login("taro@example.com", "wrong")));

        assertThat(unknownEmail).isEqualTo(wrongPassword).isNotBlank();
        verifyNoInteractions(jwtUtil, refreshTokenService);
    }

    @Test
    @DisplayName("login [email 不明] ではパスワード照合を行わない")
    void loginUnknownEmailSkipsPasswordCheck() {
        when(userMapper.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(login("nobody@example.com", "x")))
                .isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(passwordEncoder);
    }

    private String catchMessage(Runnable r) {
        try {
            r.run();
        } catch (BadCredentialsException e) {
            return e.getMessage();
        }
        throw new AssertionError("BadCredentialsException が発生しなかった");
    }
}
