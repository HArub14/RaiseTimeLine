package com.raisetimeline.backend.follow;

import lombok.Data;

@Data
public class FollowUserRow {
    private Long id;
    private String username;
    private String displayName;
    private String profileImageUrl;
    private boolean following;
}
