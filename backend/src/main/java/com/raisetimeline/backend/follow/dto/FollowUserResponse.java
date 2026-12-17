package com.raisetimeline.backend.follow.dto;

public record FollowUserResponse(
        Long id,
        String username,
        String displayName,
        String profileImageUrl,
        boolean isFollowing
) {}
