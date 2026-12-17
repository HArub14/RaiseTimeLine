package com.raisetimeline.backend.post;

import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.post.dto.CreatePostRequest;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.post.dto.UpdatePostRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @GetMapping
    public PageResponse<PostResponse> getTimeline(
            @AuthenticationPrincipal String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return postService.getTimeline(Long.parseLong(userId), page, size);
    }

    @GetMapping("/following")
    public PageResponse<PostResponse> getFollowingTimeline(
            @AuthenticationPrincipal String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return postService.getFollowingTimeline(Long.parseLong(userId), page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse createPost(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody CreatePostRequest request) {
        return postService.createPost(Long.parseLong(userId), request);
    }

    @PutMapping("/{id}")
    public PostResponse updatePost(
            @PathVariable Long id,
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody UpdatePostRequest request) {
        return postService.updatePost(id, Long.parseLong(userId), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(
            @PathVariable Long id,
            @AuthenticationPrincipal String userId) {
        postService.deletePost(id, Long.parseLong(userId));
    }
}
