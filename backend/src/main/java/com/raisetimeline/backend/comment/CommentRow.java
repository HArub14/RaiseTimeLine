package com.raisetimeline.backend.comment;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentRow {
    private Long id;
    private String content;
    private LocalDateTime createdAt;
    private Long authorId;
    private String authorUsername;
    private String authorDisplayName;
    private String authorProfileImageUrl;
}
