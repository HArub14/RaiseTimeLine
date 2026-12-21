package com.raisetimeline.backend.like.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record LikeResponse(
        @Schema(description = "いいね数", example = "3")
        long likeCount,
        @Schema(description = "自分がいいね済みかどうか")
        boolean likedByMe
) {}
