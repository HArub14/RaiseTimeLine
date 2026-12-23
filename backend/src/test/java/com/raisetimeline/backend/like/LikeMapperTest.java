package com.raisetimeline.backend.like;

import com.raisetimeline.backend.post.Post;
import com.raisetimeline.backend.post.PostMapper;
import com.raisetimeline.backend.support.Fixtures;
import com.raisetimeline.backend.support.MapperTest;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MapperTest
@DisplayName("LikeMapper")
class LikeMapperTest {

    @Autowired LikeMapper likeMapper;
    @Autowired PostMapper postMapper;
    @Autowired UserMapper userMapper;

    User taro;
    User hanako;
    Post post;

    @BeforeEach
    void setUp() {
        taro = Fixtures.user(userMapper, "taro");
        hanako = Fixtures.user(userMapper, "hanako");
        post = Fixtures.post(postMapper, taro.getId(), "投稿");
    }

    @Test
    @DisplayName("insert するといいね数が増え、いいね済み判定が true になる")
    void insert() {
        likeMapper.insert(post.getId(), hanako.getId());

        assertThat(likeMapper.countByPostId(post.getId())).isEqualTo(1);
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), hanako.getId())).isTrue();
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), taro.getId())).isFalse();
    }

    @Test
    @DisplayName("同じ投稿に同じユーザーが重複して insert しても 1 件のまま（ON CONFLICT DO NOTHING）")
    void insertIsIdempotent() {
        likeMapper.insert(post.getId(), hanako.getId());
        likeMapper.insert(post.getId(), hanako.getId());

        assertThat(likeMapper.countByPostId(post.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("同じ問い合わせを更新の前後で繰り返しても、最新の結果が返る（H2 のクエリキャッシュ対策の回帰テスト）")
    void existsReflectsLatestState() {
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), hanako.getId())).isFalse();

        likeMapper.insert(post.getId(), hanako.getId());
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), hanako.getId())).isTrue();

        likeMapper.delete(post.getId(), hanako.getId());
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), hanako.getId())).isFalse();
    }

    @Test
    @DisplayName("異なるユーザーのいいねは別々に数えられる")
    void multipleUsers() {
        likeMapper.insert(post.getId(), hanako.getId());
        likeMapper.insert(post.getId(), taro.getId());

        assertThat(likeMapper.countByPostId(post.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("delete するといいねが取り消され、未いいねの delete は何も起きない")
    void delete() {
        likeMapper.insert(post.getId(), hanako.getId());

        likeMapper.delete(post.getId(), hanako.getId());
        likeMapper.delete(post.getId(), hanako.getId());   // 2 回目は無害

        assertThat(likeMapper.countByPostId(post.getId())).isZero();
        assertThat(likeMapper.existsByPostIdAndUserId(post.getId(), hanako.getId())).isFalse();
    }

    @Test
    @DisplayName("存在しない投稿へのいいねは外部キー制約で拒否される")
    void foreignKeyViolation() {
        assertThatThrownBy(() -> likeMapper.insert(-1L, hanako.getId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
