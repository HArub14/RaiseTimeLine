package com.raisetimeline.backend.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePostRequest(
        @Schema(description = "本文", example = "本文を修正しました")
        @NotBlank(message = "投稿内容を入力してください")
        @Size(max = 280, message = "投稿は280文字以内で入力してください")
        String content
) {}
