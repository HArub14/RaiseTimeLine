package com.raisetimeline.backend.comment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

public record CommentResponse(
        @Schema(description = "コメント ID", example = "1")
        Long id,
        String content,
        LocalDateTime createdAt,
        Long authorId,
        String authorUsername,
        String authorDisplayName,
        String authorProfileImageUrl
) {}
