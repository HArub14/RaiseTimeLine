package com.raisetimeline.backend.auth.token;

import org.apache.ibatis.annotations.*;

import java.util.Optional;

@Mapper
public interface RefreshTokenMapper {

    @Select("SELECT * FROM refresh_tokens WHERE token = #{token}")
    Optional<RefreshToken> findByToken(String token);

    @Select("SELECT * FROM refresh_tokens WHERE token = #{token} FOR UPDATE")
    Optional<RefreshToken> findByTokenForUpdate(String token);

    @Insert("INSERT INTO refresh_tokens (user_id, token, expires_at) VALUES (#{userId}, #{token}, #{expiresAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(RefreshToken refreshToken);

    @Delete("DELETE FROM refresh_tokens WHERE token = #{token}")
    void deleteByToken(String token);

    @Delete("DELETE FROM refresh_tokens WHERE user_id = #{userId}")
    void deleteByUserId(Long userId);
}
