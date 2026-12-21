package com.raisetimeline.backend.upload.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record PresignResponse(
        @Schema(description = "画像を PUT する期限付き URL（10 分）")
        String uploadUrl,
        @Schema(description = "アップロード後の画像 URL", example = "https://raisetimeline-media.s3.ap-northeast-1.amazonaws.com/posts/sample.png")
        String imageUrl
) {}
