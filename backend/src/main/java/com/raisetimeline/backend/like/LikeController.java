package com.raisetimeline.backend.like;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import com.raisetimeline.backend.like.dto.LikeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "いいね", description = "投稿へのいいね")
@RestController
@RequestMapping("/api/posts/{postId}/likes")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    @Operation(summary = "いいねする", description = "すでにいいね済みでも成功し、現在の件数を返します。")
    @ApiResponse(responseCode = "404", description = "投稿が存在しない")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LikeResponse like(
            @PathVariable Long postId,
            @AuthenticationPrincipal String userId) {
        return likeService.like(postId, Long.parseLong(userId));
    }

    @Operation(summary = "いいねを取り消す", description = "いいねしていなくても成功し、現在の件数を返します。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "投稿が存在しない")
    @DeleteMapping
    public LikeResponse unlike(
            @PathVariable Long postId,
            @AuthenticationPrincipal String userId) {
        return likeService.unlike(postId, Long.parseLong(userId));
    }
}
