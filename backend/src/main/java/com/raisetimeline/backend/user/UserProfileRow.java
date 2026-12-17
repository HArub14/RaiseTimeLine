package com.raisetimeline.backend.user;

import lombok.Data;

@Data
public class UserProfileRow {
    private Long id;
    private String username;
    private String displayName;
    private String bio;
    private String profileImageUrl;
    private long postCount;
    private long followingCount;
    private long followerCount;
    private boolean following;
}
