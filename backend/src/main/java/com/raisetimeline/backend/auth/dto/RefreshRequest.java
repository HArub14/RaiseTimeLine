package com.raisetimeline.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RefreshRequest {
    @Schema(description = "リフレッシュトークン")
    @NotBlank
    private String refreshToken;
}
