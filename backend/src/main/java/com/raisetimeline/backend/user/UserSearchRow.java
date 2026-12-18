package com.raisetimeline.backend.user;

import lombok.Data;

@Data
public class UserSearchRow {
    private Long id;
    private String username;
    private String displayName;
    private String profileImageUrl;
    private boolean following;
}
