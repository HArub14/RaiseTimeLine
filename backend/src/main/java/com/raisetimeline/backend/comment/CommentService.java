package com.raisetimeline.backend.comment;

import com.raisetimeline.backend.comment.dto.CommentResponse;
import com.raisetimeline.backend.comment.dto.CreateCommentRequest;
import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.CommentNotFoundException;
import com.raisetimeline.backend.exception.ForbiddenException;
import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.post.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentMapper commentMapper;
    private final PostMapper postMapper;

    public CommentResponse createComment(Long postId, Long userId, CreateCommentRequest request) {
        if (postMapper.findOwnerById(postId) == null) throw new PostNotFoundException();

        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUserId(userId);
        comment.setContent(request.content());
        commentMapper.insert(comment);

        return commentMapper.findById(comment.getId())
                .map(this::toResponse)
                .orElseThrow(CommentNotFoundException::new);
    }

    public PageResponse<CommentResponse> getComments(Long postId, int page, int size) {
        if (postMapper.findOwnerById(postId) == null) throw new PostNotFoundException();

        int offset = page * size;
        List<CommentRow> rows = commentMapper.findByPostId(postId, size + 1, offset);
        boolean hasNext = rows.size() > size;
        List<CommentResponse> content = rows.stream()
                .limit(size)
                .map(this::toResponse)
                .toList();
        return new PageResponse<>(content, page, size, hasNext);
    }

    public void deleteComment(Long commentId, Long userId) {
        Long ownerId = commentMapper.findOwnerById(commentId);
        if (ownerId == null) throw new CommentNotFoundException();
        if (!ownerId.equals(userId)) throw new ForbiddenException();
        commentMapper.delete(commentId);
    }

    private CommentResponse toResponse(CommentRow row) {
        return new CommentResponse(
                row.getId(),
                row.getContent(),
                row.getCreatedAt(),
                row.getAuthorId(),
                row.getAuthorUsername(),
                row.getAuthorDisplayName(),
                row.getAuthorProfileImageUrl()
        );
    }
}
