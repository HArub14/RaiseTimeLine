package com.raisetimeline.backend.comment;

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
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MapperTest
@DisplayName("CommentMapper")
class CommentMapperTest {

    @Autowired CommentMapper commentMapper;
    @Autowired PostMapper postMapper;
    @Autowired UserMapper userMapper;
    @Autowired JdbcTemplate jdbc;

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
    @DisplayName("insert したコメントを投稿者情報付きで取得できる")
    void insertAndFindById() {
        Comment c = Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "応援してます");

        CommentRow row = commentMapper.findById(c.getId()).orElseThrow();

        assertThat(c.getId()).isNotNull();
        assertThat(row.getContent()).isEqualTo("応援してます");
        assertThat(row.getAuthorId()).isEqualTo(hanako.getId());
        assertThat(row.getAuthorUsername()).isEqualTo("hanako");
        assertThat(row.getAuthorDisplayName()).isEqualTo("hanakoの表示名");
        assertThat(row.getCreatedAt()).isNotNull();
    }

    @Test
    @DisplayName("存在しないコメントは空 / null")
    void notFound() {
        assertThat(commentMapper.findById(-1L)).isEmpty();
        assertThat(commentMapper.findOwnerById(-1L)).isNull();
    }

    @Test
    @DisplayName("findOwnerById はコメント投稿者の ID を返す")
    void findOwnerById() {
        Comment c = Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "x");

        assertThat(commentMapper.findOwnerById(c.getId())).isEqualTo(hanako.getId());
    }

    @Test
    @DisplayName("findByPostId は古い順に並び、LIMIT / OFFSET でページングできる")
    void findByPostIdOrderAndPaging() {
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 0, 0);
        for (int i = 0; i < 4; i++) {
            Comment c = Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "c" + i);
            jdbc.update("UPDATE comments SET created_at = ? WHERE id = ?",
                    Timestamp.valueOf(base.plusMinutes(i)), c.getId());
        }

        List<CommentRow> first = commentMapper.findByPostId(post.getId(), 3, 0);
        List<CommentRow> second = commentMapper.findByPostId(post.getId(), 3, 3);

        assertThat(first).extracting(CommentRow::getContent).containsExactly("c0", "c1", "c2");
        assertThat(second).extracting(CommentRow::getContent).containsExactly("c3");
    }

    @Test
    @DisplayName("findByPostId / countByPostId は他の投稿のコメントを含めない")
    void commentsAreScopedToPost() {
        Post other = Fixtures.post(postMapper, taro.getId(), "別の投稿");
        Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "この投稿");
        Fixtures.comment(commentMapper, other.getId(), hanako.getId(), "別の投稿");
        Fixtures.comment(commentMapper, other.getId(), hanako.getId(), "別の投稿2");

        assertThat(commentMapper.findByPostId(post.getId(), 10, 0)).hasSize(1);
        assertThat(commentMapper.countByPostId(post.getId())).isEqualTo(1);
        assertThat(commentMapper.countByPostId(other.getId())).isEqualTo(2);
    }

    @Test
    @DisplayName("delete はコメントを削除する")
    void delete() {
        Comment c = Fixtures.comment(commentMapper, post.getId(), hanako.getId(), "x");

        commentMapper.delete(c.getId());

        assertThat(commentMapper.findById(c.getId())).isEmpty();
    }
}
