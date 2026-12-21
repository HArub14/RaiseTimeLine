package com.raisetimeline.backend.follow;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import com.raisetimeline.backend.follow.dto.FollowResponse;
import com.raisetimeline.backend.follow.dto.FollowUserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "フォロー", description = "フォローの追加・解除と一覧")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @Operation(summary = "フォローする", description = "指定したユーザーをフォローします。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "自分自身はフォローできない")
    @ApiResponse(responseCode = "404", description = "ユーザーが存在しない")
    @ApiResponse(responseCode = "409", description = "すでにフォローしている")
    @PostMapping("/{username}/follow")
    public ResponseEntity<FollowResponse> follow(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.follow(Long.parseLong(userId), username));
    }

    @Operation(summary = "フォロー解除", description = "指定したユーザーのフォローを解除します。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "ユーザーが存在しない")
    @DeleteMapping("/{username}/follow")
    public ResponseEntity<FollowResponse> unfollow(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.unfollow(Long.parseLong(userId), username));
    }

    @Operation(summary = "フォロー中一覧取得", description = "指定したユーザーがフォローしているユーザーを返します。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "ユーザーが存在しない")
    @GetMapping("/{username}/following")
    public ResponseEntity<List<FollowUserResponse>> getFollowing(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.getFollowing(username, Long.parseLong(userId)));
    }

    @Operation(summary = "フォロワー一覧取得", description = "指定したユーザーのフォロワーを返します。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "ユーザーが存在しない")
    @GetMapping("/{username}/followers")
    public ResponseEntity<List<FollowUserResponse>> getFollowers(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(followService.getFollowers(username, Long.parseLong(userId)));
    }
}
