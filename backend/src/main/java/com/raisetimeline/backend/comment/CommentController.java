package com.raisetimeline.backend.comment;

import com.raisetimeline.backend.comment.dto.CommentResponse;
import com.raisetimeline.backend.comment.dto.CreateCommentRequest;
import com.raisetimeline.backend.common.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts/{postId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @GetMapping
    public PageResponse<CommentResponse> getComments(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return commentService.getComments(postId, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createComment(
            @PathVariable Long postId,
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody CreateCommentRequest request) {
        return commentService.createComment(postId, Long.parseLong(userId), request);
    }

    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            @AuthenticationPrincipal String userId) {
        commentService.deleteComment(commentId, Long.parseLong(userId));
    }
}
