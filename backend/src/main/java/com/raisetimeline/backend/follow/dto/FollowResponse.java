package com.raisetimeline.backend.follow.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record FollowResponse(
        @Schema(description = "フォロー中かどうか")
        boolean isFollowing,
        @Schema(description = "対象ユーザーのフォロワー数", example = "10")
        long followerCount
) {}
