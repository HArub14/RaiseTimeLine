package com.raisetimeline.backend.comment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateCommentRequest(
        @Schema(description = "コメント本文", example = "応援しています")
        @NotBlank(message = "コメントを入力してください")
        @Size(max = 280, message = "コメントは280字以内で入力してください")
        String content
) {}
