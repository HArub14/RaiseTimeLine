package com.raisetimeline.backend.follow;

import com.raisetimeline.backend.like.LikeMapper;
import com.raisetimeline.backend.post.Post;
import com.raisetimeline.backend.post.PostMapper;
import com.raisetimeline.backend.support.Fixtures;
import com.raisetimeline.backend.support.MapperTest;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** フォロー・いいねの状態遷移（未 → 済 → 未 → 再び済）を、実 DB（H2）で件数・判定の両方から確認する。 */
@MapperTest
@DisplayName("状態遷移: フォロー / いいね（Mapper + H2）")
class FollowLikeStateTransitionTest {

    @Autowired FollowMapper followMapper;
    @Autowired LikeMapper likeMapper;
    @Autowired UserMapper userMapper;
    @Autowired PostMapper postMapper;

    @Test
    @DisplayName("フォロー → 解除 → 再フォローで、判定とフォロワー数が毎回正しく変わる")
    void followUnfollowRefollow() {
        User a = Fixtures.user(userMapper, "a_user");
        User b = Fixtures.user(userMapper, "b_user");

        assertThat(followMapper.exists(a.getId(), b.getId())).isFalse();
        assertThat(followMapper.countFollowers(b.getId())).isZero();

        followMapper.insert(a.getId(), b.getId());
        assertThat(followMapper.exists(a.getId(), b.getId())).isTrue();
        assertThat(followMapper.countFollowers(b.getId())).isEqualTo(1);

        followMapper.delete(a.getId(), b.getId());
        assertThat(followMapper.exists(a.getId(), b.getId())).isFalse();
        assertThat(followMapper.countFollowers(b.getId())).isZero();

        followMapper.insert(a.getId(), b.getId());
        assertThat(followMapper.exists(a.getId(), b.getId())).isTrue();
        assertThat(followMapper.countFollowers(b.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("相互フォローができ、片方を解除してももう片方は残る")
    void mutualFollowIsIndependent() {
        User a = Fixtures.user(userMapper, "a_user");
        User b = Fixtures.user(userMapper, "b_user");
        followMapper.insert(a.getId(), b.getId());
        followMapper.insert(b.getId(), a.getId());

        followMapper.delete(a.getId(), b.getId());

        assertThat(followMapper.exists(a.getId(), b.getId())).isFalse();
        assertThat(followMapper.exists(b.getId(), a.getId())).isTrue();
    }

    @Test
    @DisplayName("いいね → 取り消し → 再いいねで、判定といいね数が毎回正しく変わる")
    void likeUnlikeRelike() {
        User author = Fixtures.user(userMapper, "author");
        User fan = Fixtures.user(userMapper, "fan");
        Post post = Fixtures.post(postMapper, author.getId(), "本文");

        likeMapper.insert(post.getId(), fan.getId());
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), fan.getId())).isTrue();
        assertThat(likeMapper.countByPostId(post.getId())).isEqualTo(1);

        likeMapper.delete(post.getId(), fan.getId());
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), fan.getId())).isFalse();
        assertThat(likeMapper.countByPostId(post.getId())).isZero();

        likeMapper.insert(post.getId(), fan.getId());
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), fan.getId())).isTrue();
        assertThat(likeMapper.countByPostId(post.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("複数ユーザーのいいねは別々に数えられ、1 人が取り消しても他の人の分は残る")
    void likesFromDifferentUsersAreIndependent() {
        User author = Fixtures.user(userMapper, "author");
        User fan1 = Fixtures.user(userMapper, "fan_one");
        User fan2 = Fixtures.user(userMapper, "fan_two");
        Post post = Fixtures.post(postMapper, author.getId(), "本文");
        likeMapper.insert(post.getId(), fan1.getId());
        likeMapper.insert(post.getId(), fan2.getId());
        assertThat(likeMapper.countByPostId(post.getId())).isEqualTo(2);

        likeMapper.delete(post.getId(), fan1.getId());

        assertThat(likeMapper.countByPostId(post.getId())).isEqualTo(1);
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), fan2.getId())).isTrue();
    }
}
