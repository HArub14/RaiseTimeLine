package com.raisetimeline.backend.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("CustomUserDetailsService")
class CustomUserDetailsServiceTest {

    @Mock UserMapper userMapper;
    @InjectMocks CustomUserDetailsService service;

    @Test
    @DisplayName("メールでユーザーを引き、ID を username、ハッシュをパスワードとして返す")
    void load() {
        User u = new User();
        u.setId(3L);
        u.setPasswordHash("hash");
        when(userMapper.findByEmail("a@example.com")).thenReturn(Optional.of(u));

        UserDetails details = service.loadUserByUsername("a@example.com");

        assertThat(details.getUsername()).isEqualTo("3");
        assertThat(details.getPassword()).isEqualTo("hash");
        assertThat(details.getAuthorities()).isEmpty();
    }

    @Test
    @DisplayName("存在しなければ UsernameNotFoundException")
    void notFound() {
        when(userMapper.findByEmail("x@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("x@example.com"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}
