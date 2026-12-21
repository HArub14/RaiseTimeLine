package com.raisetimeline.backend.follow.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record FollowUserResponse(
        Long id,
        String username,
        String displayName,
        String profileImageUrl,
        @Schema(description = "自分がフォロー中かどうか")
        boolean isFollowing
) {}
