package com.raisetimeline.backend.follow.dto;

public record FollowResponse(
        boolean isFollowing,
        long followerCount
) {}
