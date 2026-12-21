package com.raisetimeline.backend.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record PostResponse(
        @Schema(description = "投稿 ID", example = "1")
        Long id,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        @Schema(description = "編集済みかどうか")
        boolean edited,
        String imageUrl,
        Long authorId,
        String authorUsername,
        String authorDisplayName,
        String authorProfileImageUrl,
        long commentCount,
        long likeCount,
        @Schema(description = "自分がいいね済みかどうか")
        boolean likedByMe
) {}
