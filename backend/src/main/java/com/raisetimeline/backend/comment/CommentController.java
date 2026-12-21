package com.raisetimeline.backend.comment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import com.raisetimeline.backend.comment.dto.CommentResponse;
import com.raisetimeline.backend.comment.dto.CreateCommentRequest;
import com.raisetimeline.backend.common.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "コメント", description = "投稿へのコメント")
@RestController
@RequestMapping("/api/posts/{postId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "コメント一覧取得", description = "指定した投稿のコメントを返します。page は 0 始まり。続きがある場合は hasNext が true になります。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "投稿が存在しない")
    @GetMapping
    public PageResponse<CommentResponse> getComments(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return commentService.getComments(postId, page, size);
    }

    @Operation(summary = "コメント投稿", description = "指定した投稿にコメントします（280 字以内）。")
    @ApiResponse(responseCode = "404", description = "投稿が存在しない")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse createComment(
            @PathVariable Long postId,
            @AuthenticationPrincipal String userId,
            @Valid @RequestBody CreateCommentRequest request) {
        return commentService.createComment(postId, Long.parseLong(userId), request);
    }

    @Operation(summary = "コメント削除", description = "自分のコメントを削除します。")
    @ApiResponse(responseCode = "403", description = "他人のコメント")
    @ApiResponse(responseCode = "404", description = "コメントが存在しない")
    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(
            @PathVariable Long postId,
            @PathVariable Long commentId,
            @AuthenticationPrincipal String userId) {
        commentService.deleteComment(commentId, Long.parseLong(userId));
    }
}
