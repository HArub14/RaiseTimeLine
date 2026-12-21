package com.raisetimeline.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthResponse {
    @Schema(description = "アクセストークン（JWT）")
    private String accessToken;
    @Schema(description = "リフレッシュトークン")
    private String refreshToken;
    @Schema(description = "ユーザー ID", example = "1")
    private Long userId;
    private String username;
    private String displayName;
}
