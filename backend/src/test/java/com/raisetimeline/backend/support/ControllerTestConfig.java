package com.raisetimeline.backend.support;

import com.raisetimeline.backend.auth.jwt.JwtAuthFilter;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;

/**
 * JwtAuthFilter は @Component のため Spring Boot がサーブレットフィルタとして単独でも登録する。
 * MockMvc ではそれが Security のフィルタチェーンより前に実行され、認証情報が破棄されてしまうため、
 * 単独登録を無効にして SecurityFilterChain 内の 1 回だけ実行されるようにする。
 */
@TestConfiguration(proxyBeanMethods = false)
public class ControllerTestConfig {

    @Bean
    FilterRegistrationBean<JwtAuthFilter> jwtAuthFilterRegistration(JwtAuthFilter filter) {
        FilterRegistrationBean<JwtAuthFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
