package com.raisetimeline.backend.upload.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PresignRequest(
        @NotBlank String fileName,
        @NotBlank
        @Pattern(regexp = "image/(jpeg|png|gif|webp)", message = "jpeg/png/gif/webp のみ対応しています")
        String contentType,
        @NotBlank
        @Pattern(regexp = "posts|avatars", message = "folder は posts または avatars のみ")
        String folder
) {}
