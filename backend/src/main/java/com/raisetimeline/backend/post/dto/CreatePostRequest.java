package com.raisetimeline.backend.post.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePostRequest(
        @Schema(description = "本文", example = "今日も勉強がんばります")
        @NotBlank(message = "投稿内容を入力してください")
        @Size(max = 280, message = "投稿は280文字以内で入力してください")
        String content,
        @Schema(description = "画像 URL（任意）", example = "https://raisetimeline-media.s3.ap-northeast-1.amazonaws.com/posts/sample.png")
        String imageUrl
) {}
