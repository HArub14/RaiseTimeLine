package com.raisetimeline.backend.user;

import com.raisetimeline.backend.user.dto.UpdateAvatarRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.user.dto.UpdateProfileRequest;
import com.raisetimeline.backend.user.dto.UserProfileResponse;
import com.raisetimeline.backend.user.dto.UserSearchResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "ユーザー", description = "プロフィールとユーザー検索")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "プロフィール取得", description = "ユーザーの基本情報と投稿数・フォロー数を返します。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "ユーザーが存在しない")
    @GetMapping("/{username}")
    public ResponseEntity<UserProfileResponse> getProfile(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getProfile(username, Long.parseLong(userId)));
    }

    @Operation(summary = "ユーザーの投稿一覧取得", description = "指定したユーザーの投稿を返します。page は 0 始まり。続きがある場合は hasNext が true になります。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "ユーザーが存在しない")
    @GetMapping("/{username}/posts")
    public ResponseEntity<PageResponse<PostResponse>> getUserPosts(
            @PathVariable String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getUserPosts(username, Long.parseLong(userId), page, size));
    }

    @Operation(summary = "プロフィール更新", description = "自分の表示名と自己紹介を変更します。")
    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.updateProfile(Long.parseLong(userId), request));
    }

    @Operation(summary = "プロフィール画像更新", description = "自分のプロフィール画像の URL を変更します。画像は先にアップロード用 URL を取得して S3 に送ります。")
    @PutMapping("/me/avatar")
    public ResponseEntity<UserProfileResponse> updateAvatar(
            @RequestBody UpdateAvatarRequest request,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.updateProfileImage(Long.parseLong(userId), request.profileImageUrl()));
    }

    @Operation(summary = "ユーザー検索", description = "username または表示名の部分一致で検索します。")
    @GetMapping("/search")
    public ResponseEntity<List<UserSearchResponse>> search(
            @RequestParam String q,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.search(q, Long.parseLong(userId)));
    }
}
