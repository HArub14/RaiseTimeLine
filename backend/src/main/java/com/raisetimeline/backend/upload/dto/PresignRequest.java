package com.raisetimeline.backend.upload.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PresignRequest(
        @Schema(description = "元のファイル名", example = "photo.png")
        @NotBlank String fileName,
        @Schema(description = "画像の MIME タイプ", example = "image/png")
        @NotBlank
        @Pattern(regexp = "image/(jpeg|png|gif|webp)", message = "jpeg/png/gif/webp のみ対応しています")
        String contentType,
        @Schema(description = "保存先（posts または avatars）", example = "posts")
        @NotBlank
        @Pattern(regexp = "posts|avatars", message = "folder は posts または avatars のみ")
        String folder
) {}
