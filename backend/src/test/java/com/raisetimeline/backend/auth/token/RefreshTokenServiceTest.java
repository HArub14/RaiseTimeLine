package com.raisetimeline.backend.auth.token;

import com.raisetimeline.backend.exception.InvalidRefreshTokenException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RefreshTokenService")
class RefreshTokenServiceTest {

    @Mock RefreshTokenMapper mapper;
    @InjectMocks RefreshTokenService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "refreshExpiration", 3_600_000L); // 1 時間
    }

    private RefreshToken stored(LocalDateTime expiresAt) {
        RefreshToken rt = new RefreshToken();
        rt.setUserId(1L);
        rt.setToken("old");
        rt.setExpiresAt(expiresAt);
        return rt;
    }

    @Test
    @DisplayName("create: UUID のトークンを有効期限付きで保存して返す")
    void create() {
        LocalDateTime before = LocalDateTime.now();

        String token = service.create(1L);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(mapper).insert(captor.capture());
        RefreshToken saved = captor.getValue();
        assertThat(token).isEqualTo(saved.getToken());
        assertThat(token).hasSize(36);
        assertThat(saved.getUserId()).isEqualTo(1L);
        assertThat(saved.getExpiresAt()).isBetween(before.plusMinutes(59), LocalDateTime.now().plusMinutes(61));
    }

    @Test
    @DisplayName("create: 呼ぶたびに異なるトークンになる")
    void createIsUnique() {
        assertThat(service.create(1L)).isNotEqualTo(service.create(1L));
    }

    @Test
    @DisplayName("validate: 期限内のトークンはそのまま返す")
    void validateOk() {
        RefreshToken rt = stored(LocalDateTime.now().plusMinutes(5));
        when(mapper.findByToken("old")).thenReturn(Optional.of(rt));

        assertThat(service.validate("old")).isSameAs(rt);
    }

    @Test
    @DisplayName("validate: 存在しないトークンは InvalidRefreshTokenException")
    void validateMissing() {
        when(mapper.findByToken("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.validate("x")).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    @DisplayName("validate: 期限切れトークンは削除したうえで InvalidRefreshTokenException")
    void validateExpired() {
        when(mapper.findByToken("old")).thenReturn(Optional.of(stored(LocalDateTime.now().minusSeconds(1))));

        assertThatThrownBy(() -> service.validate("old")).isInstanceOf(InvalidRefreshTokenException.class);
        verify(mapper).deleteByToken("old");
    }

    @Test
    @DisplayName("rotate: 古いトークンを削除し、同じユーザーの新しいトークンを発行する")
    void rotate() {
        when(mapper.findByTokenForUpdate("old")).thenReturn(Optional.of(stored(LocalDateTime.now().plusMinutes(5))));

        String newToken = service.rotate("old");

        verify(mapper).deleteByToken("old");
        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(mapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(newToken).isEqualTo(captor.getValue().getToken()).isNotEqualTo("old");
    }

    @Test
    @DisplayName("rotate: 存在しないトークンは例外で、新規発行しない")
    void rotateMissing() {
        when(mapper.findByTokenForUpdate("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.rotate("x")).isInstanceOf(InvalidRefreshTokenException.class);
        verify(mapper, never()).insert(any());
    }

    @Test
    @DisplayName("rotate: 期限切れは削除して例外、新規発行しない")
    void rotateExpired() {
        when(mapper.findByTokenForUpdate("old")).thenReturn(Optional.of(stored(LocalDateTime.now().minusMinutes(1))));

        assertThatThrownBy(() -> service.rotate("old")).isInstanceOf(InvalidRefreshTokenException.class);
        verify(mapper).deleteByToken("old");
        verify(mapper, never()).insert(any());
    }

    @Test
    @DisplayName("deleteByToken: Mapper に委譲する")
    void deleteByToken() {
        service.deleteByToken("t");

        verify(mapper).deleteByToken("t");
    }
}
