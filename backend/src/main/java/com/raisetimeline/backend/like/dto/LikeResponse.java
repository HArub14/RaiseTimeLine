package com.raisetimeline.backend.like.dto;

public record LikeResponse(
        long likeCount,
        boolean likedByMe
) {}
