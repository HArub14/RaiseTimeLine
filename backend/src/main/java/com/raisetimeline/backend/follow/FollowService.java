package com.raisetimeline.backend.follow;

import com.raisetimeline.backend.exception.AlreadyFollowingException;
import com.raisetimeline.backend.exception.SelfFollowException;
import com.raisetimeline.backend.exception.UserNotFoundException;
import com.raisetimeline.backend.follow.dto.FollowResponse;
import com.raisetimeline.backend.follow.dto.FollowUserResponse;
import com.raisetimeline.backend.user.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowMapper followMapper;
    private final UserMapper userMapper;

    public FollowResponse follow(Long followerId, String targetUsername) {
        Long targetId = resolveUserId(targetUsername);
        if (followerId.equals(targetId)) throw new SelfFollowException();
        if (followMapper.exists(followerId, targetId)) throw new AlreadyFollowingException();
        followMapper.insert(followerId, targetId);
        return new FollowResponse(true, followMapper.countFollowers(targetId));
    }

    public FollowResponse unfollow(Long followerId, String targetUsername) {
        Long targetId = resolveUserId(targetUsername);
        followMapper.delete(followerId, targetId);
        return new FollowResponse(false, followMapper.countFollowers(targetId));
    }

    public List<FollowUserResponse> getFollowing(String username, Long currentUserId) {
        Long userId = resolveUserId(username);
        return followMapper.findFollowing(userId, currentUserId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<FollowUserResponse> getFollowers(String username, Long currentUserId) {
        Long userId = resolveUserId(username);
        return followMapper.findFollowers(userId, currentUserId).stream()
                .map(this::toResponse)
                .toList();
    }

    private Long resolveUserId(String username) {
        return userMapper.findByUsername(username)
                .orElseThrow(UserNotFoundException::new)
                .getId();
    }

    private FollowUserResponse toResponse(FollowUserRow row) {
        return new FollowUserResponse(
                row.getId(), row.getUsername(), row.getDisplayName(),
                row.getProfileImageUrl(), row.isFollowing()
        );
    }
}
