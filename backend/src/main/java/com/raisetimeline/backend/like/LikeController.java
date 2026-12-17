package com.raisetimeline.backend.like;

import com.raisetimeline.backend.like.dto.LikeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts/{postId}/likes")
@RequiredArgsConstructor
public class LikeController {

    private final LikeService likeService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LikeResponse like(
            @PathVariable Long postId,
            @AuthenticationPrincipal String userId) {
        return likeService.like(postId, Long.parseLong(userId));
    }

    @DeleteMapping
    public LikeResponse unlike(
            @PathVariable Long postId,
            @AuthenticationPrincipal String userId) {
        return likeService.unlike(postId, Long.parseLong(userId));
    }
}
