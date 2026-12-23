package com.raisetimeline.backend.support;

import com.raisetimeline.backend.auth.jwt.JwtUtil;

/** Controller テストで Authorization ヘッダー値を作るヘルパー。 */
public final class TestAuth {

    private TestAuth() {
    }

    public static String bearer(JwtUtil jwtUtil, long userId) {
        return "Bearer " + jwtUtil.generateToken(userId, "user" + userId);
    }
}
