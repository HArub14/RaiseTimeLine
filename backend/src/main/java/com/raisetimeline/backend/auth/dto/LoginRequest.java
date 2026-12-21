package com.raisetimeline.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @Schema(description = "メールアドレス", example = "taro@example.com")
    @NotBlank
    @Email
    private String email;

    @Schema(description = "パスワード", example = "password123")
    @NotBlank
    private String password;
}
