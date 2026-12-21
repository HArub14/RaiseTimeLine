package com.raisetimeline.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @Schema(description = "ユーザー名（英数字とアンダースコア）", example = "taro_123")
    @NotBlank
    @Size(min = 3, max = 50)
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "英数字・アンダースコアのみ使用できます")
    private String username;

    @Schema(description = "表示名", example = "太郎")
    @NotBlank
    @Size(min = 1, max = 100)
    private String displayName;

    @Schema(description = "メールアドレス", example = "taro@example.com")
    @NotBlank
    @Email
    @Size(max = 255)
    private String email;

    @Schema(description = "パスワード", example = "password123")
    @NotBlank
    @Size(min = 8, max = 128)
    private String password;
}
