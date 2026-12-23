package com.raisetimeline.backend.user;

import com.raisetimeline.backend.support.Fixtures;
import com.raisetimeline.backend.support.MapperTest;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** ユーザー検索（ILIKE）に特殊文字を渡したときの挙動（エラー推測）。 */
@MapperTest
@DisplayName("UserMapper.search: 特殊文字・エッジ入力")
class UserMapperSearchEdgeTest {

    @Autowired UserMapper userMapper;

    @ParameterizedTest(name = "SQL 特殊文字 [{0}] を渡してもエラーにならず、ユーザーを破壊しない")
    @ValueSource(strings = {"'", "\"", "\\", "; DROP TABLE users; --", "' OR '1'='1", "a'b"})
    void sqlSpecialCharactersAreParameterized(String q) {
        User me = Fixtures.user(userMapper, "me");
        Fixtures.user(userMapper, "taro");

        assertThat(userMapper.search(q, me.getId())).isEmpty();
        assertThat(userMapper.findByUsername("taro")).isPresent();
    }

    @Test
    @DisplayName("全角文字・絵文字の検索語も扱える")
    void unicodeQuery() {
        User me = Fixtures.user(userMapper, "me");
        User u = Fixtures.user(userMapper, "hanako");
        userMapper.updateProfile(u.getId(), "花子🌸", null);

        assertThat(userMapper.search("花子", me.getId())).extracting(UserSearchRow::getUsername).containsExactly("hanako");
        assertThat(userMapper.search("🌸", me.getId())).extracting(UserSearchRow::getUsername).containsExactly("hanako");
    }

    @Test
    @Disabled("既知の不具合: q の % と _ が LIKE のワイルドカードとして働き、'%' で全ユーザーが、'_' で任意 1 文字が一致する。"
            + "エスケープする修正を入れたら有効化する")
    @DisplayName("% と _ はワイルドカードではなく通常の文字として検索される")
    void wildcardsAreLiteral() {
        User me = Fixtures.user(userMapper, "me");
        Fixtures.user(userMapper, "taro");
        Fixtures.user(userMapper, "snake_case");

        assertThat(userMapper.search("%", me.getId())).isEmpty();
        assertThat(userMapper.search("_", me.getId())).extracting(UserSearchRow::getUsername).containsExactly("snake_case");
    }
}
