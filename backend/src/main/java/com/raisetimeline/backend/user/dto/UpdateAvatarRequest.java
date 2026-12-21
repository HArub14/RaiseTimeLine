package com.raisetimeline.backend.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UpdateAvatarRequest(
        @Schema(description = "プロフィール画像の URL", example = "https://raisetimeline-media.s3.ap-northeast-1.amazonaws.com/avatars/sample.png")
        String profileImageUrl
) {}
