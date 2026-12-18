package com.raisetimeline.backend.user;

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

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/{username}")
    public ResponseEntity<UserProfileResponse> getProfile(
            @PathVariable String username,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getProfile(username, Long.parseLong(userId)));
    }

    @GetMapping("/{username}/posts")
    public ResponseEntity<PageResponse<PostResponse>> getUserPosts(
            @PathVariable String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.getUserPosts(username, Long.parseLong(userId), page, size));
    }

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.updateProfile(Long.parseLong(userId), request));
    }

    @PutMapping("/me/avatar")
    public ResponseEntity<UserProfileResponse> updateAvatar(
            @RequestBody java.util.Map<String, String> body,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.updateProfileImage(Long.parseLong(userId), body.get("profileImageUrl")));
    }

    @GetMapping("/search")
    public ResponseEntity<List<UserSearchResponse>> search(
            @RequestParam String q,
            @AuthenticationPrincipal String userId) {
        return ResponseEntity.ok(userService.search(q, Long.parseLong(userId)));
    }
}
