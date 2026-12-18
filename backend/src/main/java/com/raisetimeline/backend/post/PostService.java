package com.raisetimeline.backend.post;

import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.ForbiddenException;
import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.post.dto.CreatePostRequest;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.post.dto.UpdatePostRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PostService {

    private final PostMapper postMapper;

    public PostResponse createPost(Long userId, CreatePostRequest request) {
        Post post = new Post();
        post.setUserId(userId);
        post.setContent(request.content());
        post.setImageUrl(request.imageUrl());
        postMapper.insert(post);
        return postMapper.findById(post.getId(), userId)
                .map(this::toResponse)
                .orElseThrow(PostNotFoundException::new);
    }

    public PageResponse<PostResponse> getTimeline(Long userId, int page, int size) {
        int offset = page * size;
        List<PostRow> rows = postMapper.findAllTimeline(userId, size + 1, offset);
        boolean hasNext = rows.size() > size;
        List<PostResponse> content = rows.stream()
                .limit(size)
                .map(this::toResponse)
                .toList();
        return new PageResponse<>(content, page, size, hasNext);
    }

    public PageResponse<PostResponse> getFollowingTimeline(Long userId, int page, int size) {
        int offset = page * size;
        List<PostRow> rows = postMapper.findFollowingTimeline(userId, size + 1, offset);
        boolean hasNext = rows.size() > size;
        List<PostResponse> content = rows.stream()
                .limit(size)
                .map(this::toResponse)
                .toList();
        return new PageResponse<>(content, page, size, hasNext);
    }

    public PostResponse updatePost(Long postId, Long userId, UpdatePostRequest request) {
        validateOwner(postId, userId);
        postMapper.update(postId, request.content());
        return postMapper.findById(postId, userId)
                .map(this::toResponse)
                .orElseThrow(PostNotFoundException::new);
    }

    public void deletePost(Long postId, Long userId) {
        validateOwner(postId, userId);
        postMapper.delete(postId);
    }

    private void validateOwner(Long postId, Long userId) {
        Long ownerId = postMapper.findOwnerById(postId);
        if (ownerId == null) throw new PostNotFoundException();
        if (!ownerId.equals(userId)) throw new ForbiddenException();
    }

    private PostResponse toResponse(PostRow row) {
        boolean edited = ChronoUnit.SECONDS.between(row.getCreatedAt(), row.getUpdatedAt()) > 1;
        return new PostResponse(
                row.getId(),
                row.getContent(),
                row.getCreatedAt(),
                row.getUpdatedAt(),
                edited,
                row.getImageUrl(),
                row.getAuthorId(),
                row.getAuthorUsername(),
                row.getAuthorDisplayName(),
                row.getAuthorProfileImageUrl(),
                row.getCommentCount(),
                row.getLikeCount(),
                row.isLikedByMe()
        );
    }
}
