package com.raisetimeline.backend.user;

import com.raisetimeline.backend.follow.FollowMapper;
import com.raisetimeline.backend.post.PostMapper;
import com.raisetimeline.backend.support.Fixtures;
import com.raisetimeline.backend.support.MapperTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@MapperTest
@DisplayName("UserMapper")
class UserMapperTest {

    @Autowired UserMapper userMapper;
    @Autowired PostMapper postMapper;
    @Autowired FollowMapper followMapper;

    @Test
    @DisplayName("insert すると採番された ID が設定され、各種キーで取得できる")
    void insertAndFind() {
        User u = Fixtures.user(userMapper, "taro");

        assertThat(u.getId()).isNotNull();
        assertThat(userMapper.findById(u.getId())).get()
                .extracting(User::getUsername, User::getEmail, User::getDisplayName)
                .containsExactly("taro", "taro@example.com", "taroの表示名");
        assertThat(userMapper.findByEmail("taro@example.com")).isPresent();
        assertThat(userMapper.findByUsername("taro")).isPresent();
    }

    @Test
    @DisplayName("存在しないユーザーは空の Optional が返る")
    void findNotFound() {
        assertThat(userMapper.findById(-1L)).isEmpty();
        assertThat(userMapper.findByEmail("nobody@example.com")).isEmpty();
        assertThat(userMapper.findByUsername("nobody")).isEmpty();
    }

    @Test
    @DisplayName("insert 時に created_at / updated_at が自動設定される")
    void timestampsAreSetByDefault() {
        User u = Fixtures.user(userMapper, "taro");

        User found = userMapper.findById(u.getId()).orElseThrow();
        assertThat(found.getCreatedAt()).isNotNull();
        assertThat(found.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("username の重複は UNIQUE 制約で拒否される")
    void duplicateUsername() {
        Fixtures.user(userMapper, "taro");

        User dup = new User();
        dup.setUsername("taro");
        dup.setEmail("other@example.com");
        dup.setPasswordHash("x");
        dup.setDisplayName("x");

        assertThatThrownBy(() -> userMapper.insert(dup)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("email の重複は UNIQUE 制約で拒否される")
    void duplicateEmail() {
        Fixtures.user(userMapper, "taro");

        User dup = new User();
        dup.setUsername("other");
        dup.setEmail("taro@example.com");
        dup.setPasswordHash("x");
        dup.setDisplayName("x");

        assertThatThrownBy(() -> userMapper.insert(dup)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    @DisplayName("updateProfile は表示名と自己紹介を更新し、bio に null を許容する")
    void updateProfile() {
        User u = Fixtures.user(userMapper, "taro");

        userMapper.updateProfile(u.getId(), "新しい名前", "よろしく");
        User updated = userMapper.findById(u.getId()).orElseThrow();
        assertThat(updated.getDisplayName()).isEqualTo("新しい名前");
        assertThat(updated.getBio()).isEqualTo("よろしく");

        userMapper.updateProfile(u.getId(), "新しい名前", null);
        assertThat(userMapper.findById(u.getId()).orElseThrow().getBio()).isNull();
    }

    @Test
    @DisplayName("updateProfileImage はプロフィール画像 URL を更新する")
    void updateProfileImage() {
        User u = Fixtures.user(userMapper, "taro");

        userMapper.updateProfileImage(u.getId(), "https://example.com/a.png");

        assertThat(userMapper.findById(u.getId()).orElseThrow().getProfileImageUrl())
                .isEqualTo("https://example.com/a.png");
    }

    @Test
    @DisplayName("findProfileByUsername は投稿数・フォロー数・フォロワー数・フォロー状態を集計して返す")
    void findProfile() {
        User taro = Fixtures.user(userMapper, "taro");
        User hanako = Fixtures.user(userMapper, "hanako");
        User jiro = Fixtures.user(userMapper, "jiro");
        Fixtures.post(postMapper, taro.getId(), "p1");
        Fixtures.post(postMapper, taro.getId(), "p2");
        followMapper.insert(taro.getId(), hanako.getId());   // taro は 1 人をフォロー
        followMapper.insert(hanako.getId(), taro.getId());   // taro のフォロワー 2 人
        followMapper.insert(jiro.getId(), taro.getId());

        UserProfileRow row = userMapper.findProfileByUsername("taro", hanako.getId()).orElseThrow();

        assertThat(row.getUsername()).isEqualTo("taro");
        assertThat(row.getPostCount()).isEqualTo(2);
        assertThat(row.getFollowingCount()).isEqualTo(1);
        assertThat(row.getFollowerCount()).isEqualTo(2);
        assertThat(row.isFollowing()).isTrue();   // hanako は taro をフォロー中
    }

    @Test
    @DisplayName("findProfileByUsername は未フォローなら following=false、存在しなければ空")
    void findProfileNotFollowingAndMissing() {
        User taro = Fixtures.user(userMapper, "taro");
        User hanako = Fixtures.user(userMapper, "hanako");

        UserProfileRow row = userMapper.findProfileByUsername("taro", hanako.getId()).orElseThrow();
        assertThat(row.isFollowing()).isFalse();
        assertThat(row.getPostCount()).isZero();
        assertThat(row.getFollowerCount()).isZero();

        assertThat(userMapper.findProfileByUsername("nobody", taro.getId())).isEmpty();
    }

    @Test
    @DisplayName("search は username / 表示名を大文字小文字を区別せず部分一致で検索し、username 順で返す")
    void search() {
        Fixtures.user(userMapper, "Alice_dev");
        Fixtures.user(userMapper, "bob");
        User carol = Fixtures.user(userMapper, "carol");
        userMapper.updateProfile(carol.getId(), "ALICE の友達", null);
        User me = Fixtures.user(userMapper, "me");

        List<UserSearchRow> rows = userMapper.search("alice", me.getId());

        assertThat(rows).extracting(UserSearchRow::getUsername).containsExactly("Alice_dev", "carol");
    }

    @Test
    @DisplayName("search は一致がなければ空、フォロー済みなら following=true")
    void searchNoMatchAndFollowing() {
        User me = Fixtures.user(userMapper, "me");
        User target = Fixtures.user(userMapper, "target");
        followMapper.insert(me.getId(), target.getId());

        assertThat(userMapper.search("zzz-not-found", me.getId())).isEmpty();
        assertThat(userMapper.search("target", me.getId()))
                .singleElement()
                .extracting(UserSearchRow::isFollowing).isEqualTo(true);
    }

    @Test
    @DisplayName("search は最大 30 件に制限される")
    void searchLimit() {
        User me = Fixtures.user(userMapper, "me");
        for (int i = 0; i < 35; i++) {
            Fixtures.user(userMapper, String.format("member%02d", i));
        }

        assertThat(userMapper.search("member", me.getId())).hasSize(30);
    }
}
