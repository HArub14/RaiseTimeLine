package com.raisetimeline.backend.post;

import com.raisetimeline.backend.comment.CommentMapper;
import com.raisetimeline.backend.follow.FollowMapper;
import com.raisetimeline.backend.like.LikeMapper;
import com.raisetimeline.backend.support.Fixtures;
import com.raisetimeline.backend.support.MapperTest;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MapperTest
@DisplayName("PostMapper")
class PostMapperTest {

    @Autowired PostMapper postMapper;
    @Autowired UserMapper userMapper;
    @Autowired CommentMapper commentMapper;
    @Autowired LikeMapper likeMapper;
    @Autowired FollowMapper followMapper;
    @Autowired JdbcTemplate jdbc;

    User taro;
    User hanako;

    @BeforeEach
    void setUp() {
        taro = Fixtures.user(userMapper, "taro");
        hanako = Fixtures.user(userMapper, "hanako");
    }

    /** NOW() は同一トランザクション内で同じ値になるため、並び順テスト用に作成日時を明示する。 */
    private void setCreatedAt(Long postId, LocalDateTime at) {
        jdbc.update("UPDATE posts SET created_at = ? WHERE id = ?", Timestamp.valueOf(at), postId);
    }

    private Post postAt(User author, String content, LocalDateTime at) {
        Post p = Fixtures.post(postMapper, author.getId(), content);
        setCreatedAt(p.getId(), at);
        return p;
    }

    @Test
    @DisplayName("insert した投稿を投稿者情報付きで取得できる（画像 URL も保存される）")
    void insertAndFindById() {
        Post post = new Post();
        post.setUserId(taro.getId());
        post.setContent("こんにちは");
        post.setImageUrl("https://example.com/p.png");
        postMapper.insert(post);

        PostRow row = postMapper.findById(post.getId(), taro.getId()).orElseThrow();

        assertThat(post.getId()).isNotNull();
        assertThat(row.getContent()).isEqualTo("こんにちは");
        assertThat(row.getImageUrl()).isEqualTo("https://example.com/p.png");
        assertThat(row.getAuthorId()).isEqualTo(taro.getId());
        assertThat(row.getAuthorUsername()).isEqualTo("taro");
        assertThat(row.getAuthorDisplayName()).isEqualTo("taroの表示名");
        assertThat(row.getCommentCount()).isZero();
        assertThat(row.getLikeCount()).isZero();
        assertThat(row.isLikedByMe()).isFalse();
    }

    @Test
    @DisplayName("存在しない投稿は空の Optional になる")
    void findByIdNotFound() {
        assertThat(postMapper.findById(-1L, taro.getId())).isEmpty();
    }

    @Test
    @DisplayName("コメント数・いいね数が重複せず正しく集計され、likedByMe は閲覧者ごとに変わる")
    void countsAndLikedByMe() {
        Post post = Fixtures.post(postMapper, taro.getId(), "集計テスト");
        // コメント 3 件 × いいね 2 件 の JOIN 直積でも件数が膨らまないこと
        Fixtures.comment(commentMapper, post.getId(), taro.getId(), "c1");
        Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "c2");
        Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "c3");
        likeMapper.insert(post.getId(), taro.getId());
        likeMapper.insert(post.getId(), hanako.getId());

        PostRow forTaro = postMapper.findById(post.getId(), taro.getId()).orElseThrow();
        assertThat(forTaro.getCommentCount()).isEqualTo(3);
        assertThat(forTaro.getLikeCount()).isEqualTo(2);
        assertThat(forTaro.isLikedByMe()).isTrue();

        User other = Fixtures.user(userMapper, "jiro");
        PostRow forOther = postMapper.findById(post.getId(), other.getId()).orElseThrow();
        assertThat(forOther.getLikeCount()).isEqualTo(2);
        assertThat(forOther.isLikedByMe()).isFalse();
    }

    @Test
    @DisplayName("findOwnerById は投稿者 ID を返し、存在しなければ null")
    void findOwnerById() {
        Post post = Fixtures.post(postMapper, taro.getId(), "x");

        assertThat(postMapper.findOwnerById(post.getId())).isEqualTo(taro.getId());
        assertThat(postMapper.findOwnerById(-1L)).isNull();
    }

    @Test
    @DisplayName("全体タイムラインは新しい順に並ぶ")
    void allTimelineOrder() {
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 0, 0);
        postAt(taro, "古い", base);
        postAt(hanako, "真ん中", base.plusHours(1));
        postAt(taro, "新しい", base.plusHours(2));

        List<PostRow> rows = postMapper.findAllTimeline(taro.getId(), 10, 0);

        assertThat(rows).extracting(PostRow::getContent).containsExactly("新しい", "真ん中", "古い");
    }

    @Test
    @DisplayName("全体タイムラインは LIMIT / OFFSET でページングできる")
    void allTimelinePaging() {
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 0, 0);
        for (int i = 0; i < 5; i++) {
            postAt(taro, "post" + i, base.plusMinutes(i));
        }

        assertThat(postMapper.findAllTimeline(taro.getId(), 2, 0))
                .extracting(PostRow::getContent).containsExactly("post4", "post3");
        assertThat(postMapper.findAllTimeline(taro.getId(), 2, 2))
                .extracting(PostRow::getContent).containsExactly("post2", "post1");
        assertThat(postMapper.findAllTimeline(taro.getId(), 2, 4))
                .extracting(PostRow::getContent).containsExactly("post0");
        assertThat(postMapper.findAllTimeline(taro.getId(), 2, 10)).isEmpty();
    }

    @Test
    @DisplayName("フォロー中タイムラインはフォローしているユーザーの投稿だけを返す（自分や未フォローは含まない）")
    void followingTimeline() {
        User jiro = Fixtures.user(userMapper, "jiro");
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 0, 0);
        postAt(hanako, "hanakoの投稿", base);
        postAt(jiro, "jiroの投稿(未フォロー)", base.plusMinutes(1));
        postAt(taro, "自分の投稿", base.plusMinutes(2));
        followMapper.insert(taro.getId(), hanako.getId());

        List<PostRow> rows = postMapper.findFollowingTimeline(taro.getId(), 10, 0);

        assertThat(rows).extracting(PostRow::getContent).containsExactly("hanakoの投稿");
    }

    @Test
    @DisplayName("フォローが 0 件ならフォロー中タイムラインは空")
    void followingTimelineEmpty() {
        Fixtures.post(postMapper, hanako.getId(), "x");

        assertThat(postMapper.findFollowingTimeline(taro.getId(), 10, 0)).isEmpty();
    }

    @Test
    @DisplayName("findByUserId は指定ユーザーの投稿だけを新しい順に返し、countByUserId と件数が一致する")
    void findByUserIdAndCount() {
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 0, 0);
        postAt(taro, "t1", base);
        postAt(taro, "t2", base.plusMinutes(1));
        postAt(hanako, "h1", base.plusMinutes(2));

        List<PostRow> rows = postMapper.findByUserId(taro.getId(), hanako.getId(), 10, 0);

        assertThat(rows).extracting(PostRow::getContent).containsExactly("t2", "t1");
        assertThat(postMapper.countByUserId(taro.getId())).isEqualTo(2);
        assertThat(postMapper.countByUserId(hanako.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("update は本文を書き換え、updated_at を更新する")
    void update() {
        Post post = Fixtures.post(postMapper, taro.getId(), "修正前");
        jdbc.update("UPDATE posts SET updated_at = ? WHERE id = ?",
                Timestamp.valueOf(LocalDateTime.of(2020, 1, 1, 0, 0)), post.getId());

        postMapper.update(post.getId(), "修正後");

        PostRow row = postMapper.findById(post.getId(), taro.getId()).orElseThrow();
        assertThat(row.getContent()).isEqualTo("修正後");
        assertThat(row.getUpdatedAt()).isAfter(LocalDateTime.of(2020, 1, 1, 0, 0));
    }

    @Test
    @DisplayName("delete すると投稿と、紐づくコメント・いいねも CASCADE で削除される")
    void deleteCascades() {
        Post post = Fixtures.post(postMapper, taro.getId(), "消す");
        Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "c");
        likeMapper.insert(post.getId(), hanako.getId());

        postMapper.delete(post.getId());

        assertThat(postMapper.findById(post.getId(), taro.getId())).isEmpty();
        assertThat(commentMapper.countByPostId(post.getId())).isZero();
        assertThat(likeMapper.countByPostId(post.getId())).isZero();
    }

    @Test
    @DisplayName("ユーザーを削除すると、そのユーザーの投稿も CASCADE で削除される")
    void userDeleteCascadesPosts() {
        Post post = Fixtures.post(postMapper, taro.getId(), "x");

        jdbc.update("DELETE FROM users WHERE id = ?", taro.getId());

        assertThat(postMapper.findOwnerById(post.getId())).isNull();
    }
}
