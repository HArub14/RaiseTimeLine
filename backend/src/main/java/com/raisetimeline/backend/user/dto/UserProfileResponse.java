package com.raisetimeline.backend.user.dto;

public record UserProfileResponse(
        Long id,
        String username,
        String displayName,
        String bio,
        String profileImageUrl,
        long postCount,
        long followingCount,
        long followerCount,
        boolean isFollowing,
        boolean isMe
) {}
