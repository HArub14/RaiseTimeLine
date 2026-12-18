package com.raisetimeline.backend.post;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PostRow {
    private Long id;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String imageUrl;
    private Long authorId;
    private String authorUsername;
    private String authorDisplayName;
    private String authorProfileImageUrl;
    private long commentCount;
    private long likeCount;
    private boolean likedByMe;
}
