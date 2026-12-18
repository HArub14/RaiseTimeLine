package com.raisetimeline.backend.user;

import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.UserNotFoundException;
import com.raisetimeline.backend.post.PostMapper;
import com.raisetimeline.backend.post.PostRow;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.user.dto.UpdateProfileRequest;
import com.raisetimeline.backend.user.dto.UserProfileResponse;
import com.raisetimeline.backend.user.dto.UserSearchResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserMapper userMapper;
    private final PostMapper postMapper;

    public UserProfileResponse getProfile(String username, Long currentUserId) {
        UserProfileRow row = userMapper.findProfileByUsername(username, currentUserId)
                .orElseThrow(UserNotFoundException::new);
        return toResponse(row, currentUserId);
    }

    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        userMapper.updateProfile(userId, request.displayName(), request.bio());
        User user = userMapper.findById(userId).orElseThrow(UserNotFoundException::new);
        return userMapper.findProfileByUsername(user.getUsername(), userId)
                .map(row -> toResponse(row, userId))
                .orElseThrow(UserNotFoundException::new);
    }

    public PageResponse<PostResponse> getUserPosts(String username, Long currentUserId, int page, int size) {
        User user = userMapper.findByUsername(username).orElseThrow(UserNotFoundException::new);
        int offset = page * size;
        List<PostRow> rows = postMapper.findByUserId(user.getId(), currentUserId, size + 1, offset);
        boolean hasNext = rows.size() > size;
        List<PostResponse> content = rows.stream().limit(size).map(this::toPostResponse).toList();
        return new PageResponse<>(content, page, size, hasNext);
    }

    public UserProfileResponse updateProfileImage(Long userId, String profileImageUrl) {
        userMapper.updateProfileImage(userId, profileImageUrl);
        User user = userMapper.findById(userId).orElseThrow(UserNotFoundException::new);
        return userMapper.findProfileByUsername(user.getUsername(), userId)
                .map(row -> toResponse(row, userId))
                .orElseThrow(UserNotFoundException::new);
    }

    public List<UserSearchResponse> search(String q, Long currentUserId) {
        return userMapper.search(q, currentUserId).stream()
                .map(row -> new UserSearchResponse(
                        row.getId(), row.getUsername(), row.getDisplayName(),
                        row.getProfileImageUrl(), row.isFollowing()))
                .toList();
    }

    private UserProfileResponse toResponse(UserProfileRow row, Long currentUserId) {
        return new UserProfileResponse(
                row.getId(),
                row.getUsername(),
                row.getDisplayName(),
                row.getBio(),
                row.getProfileImageUrl(),
                row.getPostCount(),
                row.getFollowingCount(),
                row.getFollowerCount(),
                row.isFollowing(),
                row.getId().equals(currentUserId)
        );
    }

    private PostResponse toPostResponse(PostRow row) {
        boolean edited = ChronoUnit.SECONDS.between(row.getCreatedAt(), row.getUpdatedAt()) > 1;
        return new PostResponse(
                row.getId(), row.getContent(), row.getCreatedAt(), row.getUpdatedAt(), edited,
                row.getImageUrl(), row.getAuthorId(), row.getAuthorUsername(), row.getAuthorDisplayName(),
                row.getAuthorProfileImageUrl(), row.getCommentCount(), row.getLikeCount(), row.isLikedByMe()
        );
    }
}
