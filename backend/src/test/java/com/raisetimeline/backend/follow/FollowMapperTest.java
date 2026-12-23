package com.raisetimeline.backend.follow;

import com.raisetimeline.backend.support.Fixtures;
import com.raisetimeline.backend.support.MapperTest;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MapperTest
@DisplayName("FollowMapper")
class FollowMapperTest {

    @Autowired FollowMapper followMapper;
    @Autowired UserMapper userMapper;
    @Autowired JdbcTemplate jdbc;

    User taro;
    User hanako;
    User jiro;

    @BeforeEach
    void setUp() {
        taro = Fixtures.user(userMapper, "taro");
        hanako = Fixtures.user(userMapper, "hanako");
        jiro = Fixtures.user(userMapper, "jiro");
    }

    @Test
    @DisplayName("insert するとフォロー関係が作られ、exists で確認できる（向きは区別される）")
    void insertAndExists() {
        followMapper.insert(taro.getId(), hanako.getId());

        assertThat(followMapper.exists(taro.getId(), hanako.getId())).isTrue();
        assertThat(followMapper.exists(hanako.getId(), taro.getId())).isFalse();
    }

    @Test
    @DisplayName("同じ問い合わせを更新の前後で繰り返しても、最新の結果が返る（H2 のクエリキャッシュ対策の回帰テスト）")
    void existsReflectsLatestState() {
        assertThat(followMapper.exists(taro.getId(), hanako.getId())).isFalse();

        followMapper.insert(taro.getId(), hanako.getId());
        assertThat(followMapper.exists(taro.getId(), hanako.getId())).isTrue();

        followMapper.delete(taro.getId(), hanako.getId());
        assertThat(followMapper.exists(taro.getId(), hanako.getId())).isFalse();
    }

    @Test
    @DisplayName("重複 insert は無視され、フォロワー数は 1 のまま（ON CONFLICT DO NOTHING）")
    void insertIsIdempotent() {
        followMapper.insert(taro.getId(), hanako.getId());
        followMapper.insert(taro.getId(), hanako.getId());

        assertThat(followMapper.countFollowers(hanako.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("自分自身のフォローは CHECK 制約で拒否される")
    void selfFollowIsRejected() {
        assertThatThrownBy(() -> followMapper.insert(taro.getId(), taro.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    @DisplayName("delete でフォロー解除でき、フォローしていなくても無害")
    void delete() {
        followMapper.insert(taro.getId(), hanako.getId());

        followMapper.delete(taro.getId(), hanako.getId());
        followMapper.delete(taro.getId(), hanako.getId());

        assertThat(followMapper.exists(taro.getId(), hanako.getId())).isFalse();
    }

    @Test
    @DisplayName("countFollowers は対象ユーザーのフォロワー数を返す")
    void countFollowers() {
        followMapper.insert(taro.getId(), jiro.getId());
        followMapper.insert(hanako.getId(), jiro.getId());

        assertThat(followMapper.countFollowers(jiro.getId())).isEqualTo(2);
        assertThat(followMapper.countFollowers(taro.getId())).isZero();
    }

    @Test
    @DisplayName("findFollowing は対象がフォローしているユーザーを新しい順に返し、閲覧者のフォロー状態を付与する")
    void findFollowing() {
        followMapper.insert(taro.getId(), hanako.getId());
        followMapper.insert(taro.getId(), jiro.getId());
        setFollowCreatedAt(taro, hanako, LocalDateTime.of(2026, 1, 1, 0, 0));
        setFollowCreatedAt(taro, jiro, LocalDateTime.of(2026, 1, 2, 0, 0));
        followMapper.insert(hanako.getId(), jiro.getId());   // 閲覧者 hanako は jiro をフォロー中

        List<FollowUserRow> rows = followMapper.findFollowing(taro.getId(), hanako.getId());

        assertThat(rows).extracting(FollowUserRow::getUsername).containsExactly("jiro", "hanako");
        assertThat(rows).extracting(FollowUserRow::isFollowing).containsExactly(true, false);
    }

    @Test
    @DisplayName("findFollowers は対象のフォロワーを新しい順に返し、閲覧者のフォロー状態を付与する")
    void findFollowers() {
        followMapper.insert(hanako.getId(), taro.getId());
        followMapper.insert(jiro.getId(), taro.getId());
        setFollowCreatedAt(hanako, taro, LocalDateTime.of(2026, 1, 1, 0, 0));
        setFollowCreatedAt(jiro, taro, LocalDateTime.of(2026, 1, 2, 0, 0));
        followMapper.insert(taro.getId(), hanako.getId());   // 閲覧者 taro は hanako をフォロー中

        List<FollowUserRow> rows = followMapper.findFollowers(taro.getId(), taro.getId());

        assertThat(rows).extracting(FollowUserRow::getUsername).containsExactly("jiro", "hanako");
        assertThat(rows).extracting(FollowUserRow::isFollowing).containsExactly(false, true);
    }

    @Test
    @DisplayName("フォロー関係がなければ一覧は空")
    void emptyLists() {
        assertThat(followMapper.findFollowing(taro.getId(), taro.getId())).isEmpty();
        assertThat(followMapper.findFollowers(taro.getId(), taro.getId())).isEmpty();
    }

    private void setFollowCreatedAt(User follower, User following, LocalDateTime at) {
        jdbc.update("UPDATE follows SET created_at = ? WHERE follower_id = ? AND following_id = ?",
                Timestamp.valueOf(at), follower.getId(), following.getId());
    }
}
