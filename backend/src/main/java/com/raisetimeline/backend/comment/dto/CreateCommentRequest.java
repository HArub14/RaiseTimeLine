package com.raisetimeline.backend.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @NotBlank(message = "コメントを入力してください")
        @Size(max = 280, message = "コメントは280字以内で入力してください")
        String content
) {}
