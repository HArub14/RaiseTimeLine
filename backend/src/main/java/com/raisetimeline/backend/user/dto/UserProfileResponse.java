package com.raisetimeline.backend.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record UserProfileResponse(
        Long id,
        String username,
        String displayName,
        String bio,
        String profileImageUrl,
        long postCount,
        long followingCount,
        long followerCount,
        @Schema(description = "自分がフォロー中かどうか")
        boolean isFollowing,
        @Schema(description = "自分自身かどうか")
        boolean isMe
) {}
