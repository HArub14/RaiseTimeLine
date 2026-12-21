package com.raisetimeline.backend.post;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.post.dto.CreatePostRequest;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.post.dto.UpdatePostRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "投稿", description = "タイムラインと投稿の作成・編集・削除")
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @Operation(summary = "全体タイムライン取得", description = "全ユーザーの投稿を返します。page は 0 始まり。続きがある場合は hasNext が true になります。")
    @GetMapping
    public PageResponse<PostResponse> getTimeline(
            @AuthenticationPrincipal String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return postService.getTimeline(Long.parseLong(userId), page, size);
    }

    @Operation(summary = "フォロー中タイムライン取得", description = "フォローしているユーザーの投稿を返します。page は 0 始まり。続きがある場合は hasNext が true になります。")
    @GetMapping("/following")
    public PageResponse<PostResponse> getFollowingTimeline(
            @AuthenticationPrincipal String userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return postService.getFollowingTimeline(Long.parseLong(userId), page, size);
    }

    @Operation(summary = "投稿作成", description = "本文（280 字以内）と任意の画像 URL で投稿します。画像は先にアップロード用 URL を取得して S3 に送ります。")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostResponse createPost(
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody CreatePostRequest request) {
        return postService.createPost(Long.parseLong(userId), request);
    }

    @Operation(summary = "投稿編集", description = "自分の投稿の本文を変更します。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", description = "他人の投稿")
    @ApiResponse(responseCode = "404", description = "投稿が存在しない")
    @PutMapping("/{id}")
    public PostResponse updatePost(
            @PathVariable Long id,
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody UpdatePostRequest request) {
        return postService.updatePost(id, Long.parseLong(userId), request);
    }

    @Operation(summary = "投稿削除", description = "自分の投稿を削除します。")
    @ApiResponse(responseCode = "403", description = "他人の投稿")
    @ApiResponse(responseCode = "404", description = "投稿が存在しない")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePost(
            @PathVariable Long id,
            @AuthenticationPrincipal String userId) {
        postService.deletePost(id, Long.parseLong(userId));
    }
}
