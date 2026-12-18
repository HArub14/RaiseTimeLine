package com.raisetimeline.backend.post.dto;

import java.time.LocalDateTime;

public record PostResponse(
        Long id,
        String content,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean edited,
        String imageUrl,
        Long authorId,
        String authorUsername,
        String authorDisplayName,
        String authorProfileImageUrl,
        long commentCount,
        long likeCount,
        boolean likedByMe
) {}
