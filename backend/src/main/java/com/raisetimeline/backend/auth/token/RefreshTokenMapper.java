package com.raisetimeline.backend.auth.token;

import org.apache.ibatis.annotations.Mapper;

import java.util.Optional;

@Mapper
public interface RefreshTokenMapper {

    void insert(RefreshToken refreshToken);

    Optional<RefreshToken> findByToken(String token);

    Optional<RefreshToken> findByTokenForUpdate(String token);

    void deleteByToken(String token);

    void deleteByUserId(Long userId);
}
