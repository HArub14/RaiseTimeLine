package com.raisetimeline.backend.follow;

import com.raisetimeline.backend.exception.AlreadyFollowingException;
import com.raisetimeline.backend.exception.SelfFollowException;
import com.raisetimeline.backend.exception.UserNotFoundException;
import com.raisetimeline.backend.follow.dto.FollowResponse;
import com.raisetimeline.backend.follow.dto.FollowUserResponse;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("FollowService")
class FollowServiceTest {

    @Mock FollowMapper followMapper;
    @Mock UserMapper userMapper;
    @InjectMocks FollowService followService;

    private void userExists(String username, long id) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        when(userMapper.findByUsername(username)).thenReturn(Optional.of(u));
    }

    private FollowUserRow userRow(long id, String username, boolean following) {
        FollowUserRow r = new FollowUserRow();
        r.setId(id);
        r.setUsername(username);
        r.setDisplayName(username + "名");
        r.setProfileImageUrl(null);
        r.setFollowing(following);
        return r;
    }

    @Test
    @DisplayName("follow: フォローを追加し、isFollowing=true と対象のフォロワー数を返す")
    void follow() {
        userExists("hanako", 2L);
        when(followMapper.exists(1L, 2L)).thenReturn(false);
        when(followMapper.countFollowers(2L)).thenReturn(8L);

        FollowResponse res = followService.follow(1L, "hanako");

        verify(followMapper).insert(1L, 2L);
        assertThat(res).isEqualTo(new FollowResponse(true, 8));
    }

    @Test
    @DisplayName("follow: 自分自身は SelfFollowException（DB には触れない）")
    void followSelf() {
        userExists("taro", 1L);

        assertThatThrownBy(() -> followService.follow(1L, "taro")).isInstanceOf(SelfFollowException.class);
        verifyNoInteractions(followMapper);
    }

    @Test
    @DisplayName("follow: すでにフォロー済みなら AlreadyFollowingException で追加しない")
    void followTwice() {
        userExists("hanako", 2L);
        when(followMapper.exists(1L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> followService.follow(1L, "hanako")).isInstanceOf(AlreadyFollowingException.class);
        verify(followMapper, never()).insert(any(), any());
    }

    @Test
    @DisplayName("follow: 存在しないユーザーは UserNotFoundException")
    void followUnknownUser() {
        when(userMapper.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> followService.follow(1L, "ghost")).isInstanceOf(UserNotFoundException.class);
        verifyNoInteractions(followMapper);
    }

    @Test
    @DisplayName("unfollow: フォローを解除し、isFollowing=false と対象のフォロワー数を返す")
    void unfollow() {
        userExists("hanako", 2L);
        when(followMapper.countFollowers(2L)).thenReturn(7L);

        FollowResponse res = followService.unfollow(1L, "hanako");

        verify(followMapper).delete(1L, 2L);
        assertThat(res).isEqualTo(new FollowResponse(false, 7));
    }

    @Test
    @DisplayName("unfollow: フォローしていない相手でも例外にならず、isFollowing=false を返す（冪等）")
    void unfollowWhenNotFollowing() {
        userExists("hanako", 2L);
        when(followMapper.countFollowers(2L)).thenReturn(0L);

        FollowResponse res = followService.unfollow(1L, "hanako");

        assertThat(res).isEqualTo(new FollowResponse(false, 0));
    }

    @Test
    @DisplayName("unfollow: 存在しないユーザーは UserNotFoundException")
    void unfollowUnknownUser() {
        when(userMapper.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> followService.unfollow(1L, "ghost")).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("getFollowing: 対象ユーザーの ID と閲覧者の ID で検索し、レスポンスに変換する")
    void getFollowing() {
        userExists("hanako", 2L);
        when(followMapper.findFollowing(2L, 1L))
                .thenReturn(List.of(userRow(3, "jiro", true), userRow(4, "saburo", false)));

        List<FollowUserResponse> res = followService.getFollowing("hanako", 1L);

        assertThat(res).extracting(FollowUserResponse::username).containsExactly("jiro", "saburo");
        assertThat(res).extracting(FollowUserResponse::isFollowing).containsExactly(true, false);
        assertThat(res.get(0).displayName()).isEqualTo("jiro名");
    }

    @Test
    @DisplayName("getFollowers: 対象ユーザーのフォロワーを返す。存在しないユーザーは UserNotFoundException")
    void getFollowers() {
        userExists("hanako", 2L);
        when(followMapper.findFollowers(2L, 1L)).thenReturn(List.of(userRow(3, "jiro", false)));
        when(userMapper.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThat(followService.getFollowers("hanako", 1L))
                .extracting(FollowUserResponse::username).containsExactly("jiro");
        assertThatThrownBy(() -> followService.getFollowers("ghost", 1L)).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    @DisplayName("一覧が空なら空リストを返す")
    void emptyLists() {
        userExists("hanako", 2L);
        when(followMapper.findFollowing(2L, 1L)).thenReturn(List.of());

        assertThat(followService.getFollowing("hanako", 1L)).isEmpty();
    }
}
