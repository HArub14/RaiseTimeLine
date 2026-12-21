package com.raisetimeline.backend.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Schema(description = "表示名", example = "太郎")
        @NotBlank(message = "表示名を入力してください")
        @Size(max = 100, message = "表示名は100字以内で入力してください")
        String displayName,

        @Schema(description = "自己紹介（任意）", example = "受験勉強中です")
        @Size(max = 160, message = "自己紹介は160字以内で入力してください")
        String bio
) {}
