package com.raisetimeline.backend.like;

import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.like.dto.LikeResponse;
import com.raisetimeline.backend.post.PostMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LikeService {

    private final LikeMapper likeMapper;
    private final PostMapper postMapper;

    public LikeResponse like(Long postId, Long userId) {
        if (postMapper.findOwnerById(postId) == null) throw new PostNotFoundException();
        likeMapper.insert(postId, userId);
        return buildResponse(postId, userId);
    }

    public LikeResponse unlike(Long postId, Long userId) {
        if (postMapper.findOwnerById(postId) == null) throw new PostNotFoundException();
        likeMapper.delete(postId, userId);
        return buildResponse(postId, userId);
    }

    private LikeResponse buildResponse(Long postId, Long userId) {
        long likeCount = likeMapper.countByPostId(postId);
        boolean likedByMe = likeMapper.existsByPostIdAndUserId(postId, userId);
        return new LikeResponse(likeCount, likedByMe);
    }
}
