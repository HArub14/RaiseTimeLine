package com.raisetimeline.backend.follow;

import com.raisetimeline.backend.follow.dto.FollowResponse;
import com.raisetimeline.backend.follow.dto.FollowUserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @PostMapping("/{username}/follow")
    public ResponseEntity<FollowResponse> follow(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.follow(Long.parseLong(userId), username));
    }

    @DeleteMapping("/{username}/follow")
    public ResponseEntity<FollowResponse> unfollow(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.unfollow(Long.parseLong(userId), username));
    }

    @GetMapping("/{username}/following")
    public ResponseEntity<List<FollowUserResponse>> getFollowing(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.getFollowing(username, Long.parseLong(userId)));
    }

    @GetMapping("/{username}/followers")
    public ResponseEntity<List<FollowUserResponse>> getFollowers(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.getFollowers(username, Long.parseLong(userId)));
    }
}
