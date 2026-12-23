package com.raisetimeline.backend.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("JwtUtil")
class JwtUtilTest {

    private static final String SECRET = "unit-test-secret-key-unit-test-secret-key-0123456789";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);

    @Test
    @DisplayName("生成したトークンから subject と username を取り出せる")
    void generateAndParse() {
        String token = jwtUtil.generateToken(42L, "taro");

        assertThat(jwtUtil.isValid(token)).isTrue();
        assertThat(jwtUtil.getSubject(token)).isEqualTo("42");
        assertThat(jwtUtil.getUsername(token)).isEqualTo("taro");
    }

    @Test
    @DisplayName("有効期限は設定した access-expiration に従う")
    void expiration() {
        long before = System.currentTimeMillis();
        Claims claims = jwtUtil.parseToken(jwtUtil.generateToken(1L, "taro"));

        long ttl = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();
        assertThat(ttl).isBetween(59_000L, 61_000L);
        assertThat(claims.getExpiration().getTime()).isGreaterThan(before);
    }

    @Test
    @DisplayName("期限切れトークンは無効")
    void expiredToken() {
        JwtUtil expiring = new JwtUtil(SECRET, -1_000);

        String token = expiring.generateToken(1L, "taro");

        assertThat(jwtUtil.isValid(token)).isFalse();
        assertThatThrownBy(() -> jwtUtil.parseToken(token)).isInstanceOf(io.jsonwebtoken.ExpiredJwtException.class);
    }

    @Test
    @DisplayName("別の秘密鍵で署名されたトークンは無効")
    void wrongSignature() {
        JwtUtil other = new JwtUtil("another-secret-key-another-secret-key-0123456789", 60_000);

        assertThat(jwtUtil.isValid(other.generateToken(1L, "taro"))).isFalse();
    }

    @Test
    @DisplayName("改ざんされたトークンは無効")
    void tamperedToken() {
        String token = jwtUtil.generateToken(1L, "taro");
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA");

        assertThat(jwtUtil.isValid(tampered)).isFalse();
    }

    @Test
    @DisplayName("署名なし（alg=none）のトークンは受け付けない")
    void unsignedToken() {
        String unsigned = Jwts.builder().subject("1").expiration(new Date(System.currentTimeMillis() + 60_000)).compact();

        assertThat(jwtUtil.isValid(unsigned)).isFalse();
    }

    @Test
    @DisplayName("JWT の形式でない文字列・空文字・null は無効")
    void malformed() {
        assertThat(jwtUtil.isValid("not-a-jwt")).isFalse();
        assertThat(jwtUtil.isValid("")).isFalse();
        assertThat(jwtUtil.isValid(null)).isFalse();
    }

    @Test
    @DisplayName("同じ秘密鍵を使う別インスタンスで生成したトークンも検証できる")
    void sameSecretDifferentInstance() {
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        String token = Jwts.builder().subject("7").signWith(key).compact();

        assertThat(jwtUtil.getSubject(token)).isEqualTo("7");
    }
}
