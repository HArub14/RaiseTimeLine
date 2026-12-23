package com.raisetimeline.backend.auth.token;

import com.raisetimeline.backend.support.Fixtures;
import com.raisetimeline.backend.support.MapperTest;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MapperTest
@DisplayName("RefreshTokenMapper")
class RefreshTokenMapperTest {

    @Autowired RefreshTokenMapper refreshTokenMapper;
    @Autowired UserMapper userMapper;
    @Autowired JdbcTemplate jdbc;

    User taro;

    @BeforeEach
    void setUp() {
        taro = Fixtures.user(userMapper, "taro");
    }

    private RefreshToken token(Long userId, String value) {
        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setToken(value);
        rt.setExpiresAt(LocalDateTime.of(2030, 1, 1, 0, 0));
        refreshTokenMapper.insert(rt);
        return rt;
    }

    @Test
    @DisplayName("insert したトークンを token 値で取得できる")
    void insertAndFindByToken() {
        RefreshToken saved = token(taro.getId(), "token-1");

        RefreshToken found = refreshTokenMapper.findByToken("token-1").orElseThrow();

        assertThat(saved.getId()).isNotNull();
        assertThat(found.getUserId()).isEqualTo(taro.getId());
        assertThat(found.getExpiresAt()).isEqualTo(LocalDateTime.of(2030, 1, 1, 0, 0));
        assertThat(found.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("存在しないトークンは空の Optional")
    void notFound() {
        assertThat(refreshTokenMapper.findByToken("nope")).isEmpty();
        assertThat(refreshTokenMapper.findByTokenForUpdate("nope")).isEmpty();
    }

    @Test
    @DisplayName("findByTokenForUpdate（SELECT ... FOR UPDATE）でも取得できる")
    void findByTokenForUpdate() {
        token(taro.getId(), "token-1");

        assertThat(refreshTokenMapper.findByTokenForUpdate("token-1")).isPresent();
    }

    @Test
    @DisplayName("同じトークン値の重複は UNIQUE 制約で拒否される")
    void duplicateToken() {
        token(taro.getId(), "dup");

        assertThatThrownBy(() -> token(taro.getId(), "dup")).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("deleteByToken は指定トークンだけを削除する")
    void deleteByToken() {
        token(taro.getId(), "a");
        token(taro.getId(), "b");

        refreshTokenMapper.deleteByToken("a");

        assertThat(refreshTokenMapper.findByToken("a")).isEmpty();
        assertThat(refreshTokenMapper.findByToken("b")).isPresent();
    }

    @Test
    @DisplayName("deleteByUserId は指定ユーザーの全トークンを削除し、他ユーザーには影響しない")
    void deleteByUserId() {
        User hanako = Fixtures.user(userMapper, "hanako");
        token(taro.getId(), "a");
        token(taro.getId(), "b");
        token(hanako.getId(), "c");

        refreshTokenMapper.deleteByUserId(taro.getId());

        assertThat(refreshTokenMapper.findByToken("a")).isEmpty();
        assertThat(refreshTokenMapper.findByToken("b")).isEmpty();
        assertThat(refreshTokenMapper.findByToken("c")).isPresent();
    }

    @Test
    @DisplayName("ユーザーを削除するとリフレッシュトークンも CASCADE で削除される")
    void cascadeOnUserDelete() {
        token(taro.getId(), "a");

        jdbc.update("DELETE FROM users WHERE id = ?", taro.getId());

        assertThat(refreshTokenMapper.findByToken("a")).isEmpty();
    }
}
