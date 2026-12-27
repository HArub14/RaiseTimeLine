package com.raisetimeline.backend.auth;

import com.raisetimeline.backend.auth.dto.AuthResponse;
import com.raisetimeline.backend.auth.dto.LoginRequest;
import com.raisetimeline.backend.auth.dto.RegisterRequest;
import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.auth.token.RefreshTokenService;
import com.raisetimeline.backend.exception.EmailAlreadyExistsException;
import com.raisetimeline.backend.exception.UsernameAlreadyExistsException;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final RefreshTokenService refreshTokenService;

    public AuthResponse register(RegisterRequest request) {
        if (userMapper.findByUsername(request.getUsername()).isPresent()) {
            throw new UsernameAlreadyExistsException();
        }
        if (userMapper.findByEmail(request.getEmail()).isPresent()) {
            throw new EmailAlreadyExistsException();
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setDisplayName(request.getDisplayName());
        userMapper.insert(user);
        logSucceeded("auth.register.succeeded", user.getId());

        String accessToken = jwtUtil.generateToken(user.getId(), user.getUsername());
        String refreshToken = refreshTokenService.create(user.getId());
        return new AuthResponse(accessToken, refreshToken, user.getId(), user.getUsername(), user.getDisplayName());
    }

    public AuthResponse login(LoginRequest request) {
        User user = userMapper.findByEmail(request.getEmail())
                .orElseThrow(() -> {
                    log.atWarn().addKeyValue("event", "auth.login.failed")
                            .addKeyValue("reason", "unknown_user").log("login failed");
                    return new BadCredentialsException("メールアドレスまたはパスワードが正しくありません");
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            log.atWarn().addKeyValue("event", "auth.login.failed")
                    .addKeyValue("reason", "bad_password").addKeyValue("userId", user.getId()).log("login failed");
            throw new BadCredentialsException("メールアドレスまたはパスワードが正しくありません");
        }

        String accessToken = jwtUtil.generateToken(user.getId(), user.getUsername());
        String refreshToken = refreshTokenService.create(user.getId());
        logSucceeded("auth.login.succeeded", user.getId());
        return new AuthResponse(accessToken, refreshToken, user.getId(), user.getUsername(), user.getDisplayName());
    }

    public AuthResponse refresh(String refreshToken) {
        var rt = refreshTokenService.validate(refreshToken);
        User user = userMapper.findById(rt.getUserId())
                .orElseThrow(() -> new BadCredentialsException("ユーザーが見つかりません"));

        String newRefreshToken = refreshTokenService.rotate(refreshToken);
        String newAccessToken = jwtUtil.generateToken(user.getId(), user.getUsername());
        return new AuthResponse(newAccessToken, newRefreshToken, user.getId(), user.getUsername(), user.getDisplayName());
    }

    public void logout(String refreshToken) {
        refreshTokenService.deleteByToken(refreshToken);
        log.atInfo().addKeyValue("event", "auth.logout.succeeded").log("logout");
    }

    private void logSucceeded(String event, Long userId) {
        log.atInfo().addKeyValue("event", event).addKeyValue("userId", userId).log("authentication succeeded");
    }
}
