package com.raisetimeline.backend.user;

import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.UserNotFoundException;
import com.raisetimeline.backend.post.PostMapper;
import com.raisetimeline.backend.post.PostRow;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.user.dto.UpdateProfileRequest;
import com.raisetimeline.backend.user.dto.UserProfileResponse;
import com.raisetimeline.backend.user.dto.UserSearchResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService")
class UserServiceTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

    @Mock UserMapper userMapper;
    @Mock PostMapper postMapper;
    @InjectMocks UserService userService;

    private UserProfileRow profileRow(long id, String username) {
        UserProfileRow r = new UserProfileRow();
        r.setId(id);
        r.setUsername(username);
        r.setDisplayName(username + "名");
        r.setBio("bio");
        r.setPostCount(4);
        r.setFollowingCount(5);
        r.setFollowerCount(6);
        r.setFollowing(true);
        return r;
    }

    private User user(long id, String username) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        return u;
    }

    private PostRow postRow(long id) {
        PostRow r = new PostRow();
        r.setId(id);
        r.setContent("p" + id);
        r.setCreatedAt(T0);
        r.setUpdatedAt(T0.plusMinutes(1));
        r.setAuthorId(1L);
        r.setAuthorUsername("taro");
        return r;
    }

    @Test
    @DisplayName("getProfile: 集計値を詰め替え、閲覧者が本人なら isMe=true")
    void getProfileIsMe() {
        when(userMapper.findProfileByUsername("taro", 1L)).thenReturn(Optional.of(profileRow(1, "taro")));

        UserProfileResponse res = userService.getProfile("taro", 1L);

        assertThat(res.username()).isEqualTo("taro");
        assertThat(res.postCount()).isEqualTo(4);
        assertThat(res.followingCount()).isEqualTo(5);
        assertThat(res.followerCount()).isEqualTo(6);
        assertThat(res.isFollowing()).isTrue();
        assertThat(res.isMe()).isTrue();
    }

    @Test
    @DisplayName("getProfile: 他人のプロフィールなら isMe=false")
    void getProfileOther() {
        when(userMapper.findProfileByUsername("hanako", 1L)).thenReturn(Optional.of(profileRow(2, "hanako")));

        assertThat(userService.getProfile("hanako", 1L).isMe()).isFalse();
    }

    @Test
    @DisplayName("getProfile: 存在しないユーザーは UserNotFoundException")
    void getProfileNotFound() {
        when(userMapper.findProfileByUsername("ghost", 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getProfile("ghost", 1L)).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("updateProfile: 更新後のプロフィールを返す")
    void updateProfile() {
        when(userMapper.findById(1L)).thenReturn(Optional.of(user(1, "taro")));
        when(userMapper.findProfileByUsername("taro", 1L)).thenReturn(Optional.of(profileRow(1, "taro")));

        UserProfileResponse res = userService.updateProfile(1L, new UpdateProfileRequest("新名", "新bio"));

        verify(userMapper).updateProfile(1L, "新名", "新bio");
        assertThat(res.isMe()).isTrue();
    }

    @Test
    @DisplayName("updateProfile: 更新後にユーザーが見つからなければ UserNotFoundException")
    void updateProfileUserMissing() {
        when(userMapper.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateProfile(1L, new UpdateProfileRequest("n", null)))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("updateProfileImage: 画像 URL を更新し、更新後のプロフィールを返す")
    void updateProfileImage() {
        when(userMapper.findById(1L)).thenReturn(Optional.of(user(1, "taro")));
        when(userMapper.findProfileByUsername("taro", 1L)).thenReturn(Optional.of(profileRow(1, "taro")));

        UserProfileResponse res = userService.updateProfileImage(1L, "https://example.com/a.png");

        verify(userMapper).updateProfileImage(1L, "https://example.com/a.png");
        assertThat(res.username()).isEqualTo("taro");
    }

    @Test
    @DisplayName("getUserPosts: 次ページの有無を判定し、編集済みフラグを計算する")
    void getUserPosts() {
        when(userMapper.findByUsername("taro")).thenReturn(Optional.of(user(1, "taro")));
        when(postMapper.findByUserId(1L, 9L, 3, 0))
                .thenReturn(new ArrayList<>(List.of(postRow(1), postRow(2), postRow(3))));

        PageResponse<PostResponse> page = userService.getUserPosts("taro", 9L, 0, 2);

        assertThat(page.content()).extracting(PostResponse::id).containsExactly(1L, 2L);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.content().get(0).edited()).isTrue();   // 更新が 1 分後
    }

    @Test
    @DisplayName("getUserPosts: 存在しないユーザーは UserNotFoundException")
    void getUserPostsNotFound() {
        when(userMapper.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserPosts("ghost", 1L, 0, 20))
                .isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(postMapper);
    }

    @Test
    @DisplayName("search: 検索結果をレスポンスに変換する")
    void search() {
        UserSearchRow r = new UserSearchRow();
        r.setId(2L);
        r.setUsername("hanako");
        r.setDisplayName("花子");
        r.setFollowing(true);
        when(userMapper.search("han", 1L)).thenReturn(List.of(r));

        List<UserSearchResponse> res = userService.search("han", 1L);

        assertThat(res).singleElement().satisfies(x -> {
            assertThat(x.username()).isEqualTo("hanako");
            assertThat(x.isFollowing()).isTrue();
        });
    }
}
