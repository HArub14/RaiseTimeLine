package com.raisetimeline.backend.auth.token;

import com.raisetimeline.backend.exception.InvalidRefreshTokenException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private final RefreshTokenMapper refreshTokenMapper;

    @Value("${app.jwt.refresh-expiration}")
    private long refreshExpiration;

    public String create(Long userId) {
        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setToken(UUID.randomUUID().toString());
        rt.setExpiresAt(LocalDateTime.now().plusSeconds(refreshExpiration / 1000));
        refreshTokenMapper.insert(rt);
        return rt.getToken();
    }

    public RefreshToken validate(String token) {
        RefreshToken rt = refreshTokenMapper.findByToken(token)
                .orElseThrow(InvalidRefreshTokenException::new);
        if (rt.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenMapper.deleteByToken(token);
            throw new InvalidRefreshTokenException();
        }
        return rt;
    }

    @Transactional
    public String rotate(String oldToken) {
        RefreshToken rt = refreshTokenMapper.findByTokenForUpdate(oldToken)
                .orElseThrow(InvalidRefreshTokenException::new);
        if (rt.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenMapper.deleteByToken(oldToken);
            throw new InvalidRefreshTokenException();
        }
        refreshTokenMapper.deleteByToken(oldToken);
        return create(rt.getUserId());
    }

    public void deleteByToken(String token) {
        refreshTokenMapper.deleteByToken(token);
    }
}
