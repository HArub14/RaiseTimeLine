package com.raisetimeline.backend.user.dto;

public record UserSearchResponse(
        Long id,
        String username,
        String displayName,
        String profileImageUrl,
        boolean isFollowing
) {}
