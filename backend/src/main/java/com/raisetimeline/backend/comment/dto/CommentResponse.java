package com.raisetimeline.backend.comment.dto;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        String content,
        LocalDateTime createdAt,
        Long authorId,
        String authorUsername,
        String authorDisplayName,
        String authorProfileImageUrl
) {}
