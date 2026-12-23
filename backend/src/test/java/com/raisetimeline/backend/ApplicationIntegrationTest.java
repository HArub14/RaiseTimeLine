package com.raisetimeline.backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Controller → Service → Mapper(MyBatis) → H2 を実際に貫通させる結合テスト。
 * 各テストはトランザクション内で実行され、終了時にロールバックされる。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("結合テスト（全レイヤー + インメモリ H2）")
class ApplicationIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;

    /** 登録したユーザーの認証情報。 */
    private record Session(String accessToken, String refreshToken, long userId, String username) {
        String bearer() {
            return "Bearer " + accessToken;
        }
    }

    private Session register(String username) throws Exception {
        String body = "{\"username\":\"%s\",\"displayName\":\"%s の表示名\",\"email\":\"%s@example.com\",\"password\":\"password123\"}"
                .formatted(username, username, username);
        String res = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new Session(JsonPath.read(res, "$.accessToken"), JsonPath.read(res, "$.refreshToken"),
                ((Number) JsonPath.read(res, "$.userId")).longValue(), username);
    }

    private MockHttpServletRequestBuilder as(Session s, MockHttpServletRequestBuilder builder) {
        return builder.header(HttpHeaders.AUTHORIZATION, s.bearer());
    }

    private long createPost(Session s, String content) throws Exception {
        String res = mockMvc.perform(as(s, post("/api/posts")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + content + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(res, "$.id")).longValue();
    }

    @Test
    @DisplayName("テストは開発用 PostgreSQL ではなくインメモリ H2 に接続している（安全確認）")
    void usesInMemoryH2() throws Exception {
        try (var conn = dataSource.getConnection()) {
            String url = conn.getMetaData().getURL();
            assertThat(url).startsWith("jdbc:h2:mem:");
            assertThat(url).doesNotContain("5432").doesNotContain("postgresql");
        }
    }

    @Test
    @DisplayName("保護された API は認証なしだと 401")
    void protectedEndpointsRequireAuth() throws Exception {
        mockMvc.perform(get("/api/posts")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/search").param("q", "a")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/upload/presign")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("認証: 登録 → 重複拒否 → ログイン → 誤パスワード拒否")
    void authFlow() throws Exception {
        register("alice");

        String dup = "{\"username\":\"alice\",\"displayName\":\"x\",\"email\":\"other@example.com\",\"password\":\"password123\"}";
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(dup))
                .andExpect(status().isConflict());
        String dupEmail = "{\"username\":\"other\",\"displayName\":\"x\",\"email\":\"alice@example.com\",\"password\":\"password123\"}";
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(dupEmail))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"password123\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("認証: パスワードは平文で保存されない")
    void passwordIsHashed() throws Exception {
        register("alice");

        // テストのトランザクション内（未コミット）のデータを読むため、同じ接続を使う JdbcTemplate で取得する
        String hash = jdbc.queryForObject("SELECT password_hash FROM users WHERE username = 'alice'", String.class);

        assertThat(hash).startsWith("$2").isNotEqualTo("password123");
    }

    @Test
    @DisplayName("認証: リフレッシュトークンは 1 回使うと無効になり（ローテーション）、ログアウトでも無効になる")
    void refreshTokenRotationAndLogout() throws Exception {
        Session alice = register("alice");

        String res = mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + alice.refreshToken() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String newRefresh = JsonPath.read(res, "$.refreshToken");
        assertThat(newRefresh).isNotEqualTo(alice.refreshToken());

        // 使用済みトークンは再利用できない
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + alice.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());

        // ログアウト後は新しいトークンも使えない
        mockMvc.perform(post("/api/auth/logout").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + newRefresh + "\"}"))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + newRefresh + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("投稿: 作成 → タイムライン反映 → 編集（本人のみ）→ 削除（本人のみ）")
    void postLifecycle() throws Exception {
        Session alice = register("alice");
        Session bob = register("bob");

        long id = createPost(alice, "はじめての投稿");

        mockMvc.perform(as(bob, get("/api/posts")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id))
                .andExpect(jsonPath("$.content[0].content").value("はじめての投稿"))
                .andExpect(jsonPath("$.content[0].authorUsername").value("alice"))
                .andExpect(jsonPath("$.content[0].edited").value(false));

        // 他人は編集・削除できない
        mockMvc.perform(as(bob, put("/api/posts/" + id)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"乗っ取り\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(bob, delete("/api/posts/" + id))).andExpect(status().isForbidden());

        // 本人は編集できる
        mockMvc.perform(as(alice, put("/api/posts/" + id)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"編集しました\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("編集しました"));

        // 本人は削除でき、削除後は 404
        mockMvc.perform(as(alice, delete("/api/posts/" + id))).andExpect(status().isNoContent());
        mockMvc.perform(as(alice, delete("/api/posts/" + id))).andExpect(status().isNotFound());
        mockMvc.perform(as(alice, get("/api/posts")))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @DisplayName("投稿: 280 字超は拒否され、保存されない")
    void postTooLong() throws Exception {
        Session alice = register("alice");

        mockMvc.perform(as(alice, post("/api/posts")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + "あ".repeat(281) + "\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(as(alice, get("/api/posts"))).andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @DisplayName("ページング: size を超える件数があると hasNext=true になり、次ページを取得できる")
    void paging() throws Exception {
        Session alice = register("alice");
        for (int i = 0; i < 5; i++) {
            createPost(alice, "投稿" + i);
        }

        mockMvc.perform(as(alice, get("/api/posts")).param("page", "0").param("size", "2"))
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.hasNext").value(true));
        mockMvc.perform(as(alice, get("/api/posts")).param("page", "2").param("size", "2"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("いいね: 件数と likedByMe は閲覧者ごとに正しく、二重いいねしても 1 件、取り消しで戻る")
    void likes() throws Exception {
        Session alice = register("alice");
        Session bob = register("bob");
        long id = createPost(alice, "いいねして");

        mockMvc.perform(as(bob, post("/api/posts/" + id + "/likes")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.likeCount").value(1))
                .andExpect(jsonPath("$.likedByMe").value(true));
        mockMvc.perform(as(bob, post("/api/posts/" + id + "/likes")))
                .andExpect(jsonPath("$.likeCount").value(1));

        mockMvc.perform(as(alice, get("/api/posts")))
                .andExpect(jsonPath("$.content[0].likeCount").value(1))
                .andExpect(jsonPath("$.content[0].likedByMe").value(false));
        mockMvc.perform(as(bob, get("/api/posts")))
                .andExpect(jsonPath("$.content[0].likedByMe").value(true));

        mockMvc.perform(as(bob, delete("/api/posts/" + id + "/likes")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(0))
                .andExpect(jsonPath("$.likedByMe").value(false));
        mockMvc.perform(as(bob, post("/api/posts/99999/likes"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("コメント: 投稿 → 一覧 → コメント数の反映 → 本人のみ削除")
    void comments() throws Exception {
        Session alice = register("alice");
        Session bob = register("bob");
        long postId = createPost(alice, "コメントください");

        String res = mockMvc.perform(as(bob, post("/api/posts/" + postId + "/comments"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"応援してます\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.authorUsername").value("bob"))
                .andReturn().getResponse().getContentAsString();
        long commentId = ((Number) JsonPath.read(res, "$.id")).longValue();

        mockMvc.perform(as(alice, get("/api/posts/" + postId + "/comments")))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].content").value("応援してます"));
        mockMvc.perform(as(alice, get("/api/posts")))
                .andExpect(jsonPath("$.content[0].commentCount").value(1));

        mockMvc.perform(as(alice, delete("/api/posts/" + postId + "/comments/" + commentId)))
                .andExpect(status().isForbidden());
        mockMvc.perform(as(bob, delete("/api/posts/" + postId + "/comments/" + commentId)))
                .andExpect(status().isNoContent());
        mockMvc.perform(as(alice, get("/api/posts/" + postId + "/comments")))
                .andExpect(jsonPath("$.content.length()").value(0));
        mockMvc.perform(as(bob, get("/api/posts/99999/comments"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("フォロー: フォロー中タイムライン・プロフィール集計・一覧・解除が連動する")
    void followFlow() throws Exception {
        Session alice = register("alice");
        Session bob = register("bob");
        Session carol = register("carol");
        createPost(bob, "bobの投稿");
        createPost(carol, "carolの投稿");

        // フォロー前: フォロー中タイムラインは空
        mockMvc.perform(as(alice, get("/api/posts/following")))
                .andExpect(jsonPath("$.content.length()").value(0));

        mockMvc.perform(as(alice, post("/api/users/bob/follow")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFollowing").value(true))
                .andExpect(jsonPath("$.followerCount").value(1));
        mockMvc.perform(as(alice, post("/api/users/bob/follow"))).andExpect(status().isConflict());
        mockMvc.perform(as(alice, post("/api/users/alice/follow"))).andExpect(status().isBadRequest());
        mockMvc.perform(as(alice, post("/api/users/ghost/follow"))).andExpect(status().isNotFound());

        // フォロー中タイムラインには bob の投稿だけ
        mockMvc.perform(as(alice, get("/api/posts/following")))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].authorUsername").value("bob"));

        // プロフィールの集計
        mockMvc.perform(as(alice, get("/api/users/bob")))
                .andExpect(jsonPath("$.postCount").value(1))
                .andExpect(jsonPath("$.followerCount").value(1))
                .andExpect(jsonPath("$.isFollowing").value(true))
                .andExpect(jsonPath("$.isMe").value(false));
        mockMvc.perform(as(alice, get("/api/users/alice")))
                .andExpect(jsonPath("$.followingCount").value(1))
                .andExpect(jsonPath("$.isMe").value(true));

        // 一覧
        mockMvc.perform(as(alice, get("/api/users/alice/following")))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("bob"));
        mockMvc.perform(as(carol, get("/api/users/bob/followers")))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("alice"))
                .andExpect(jsonPath("$[0].isFollowing").value(false));

        // 解除
        mockMvc.perform(as(alice, delete("/api/users/bob/follow")))
                .andExpect(jsonPath("$.isFollowing").value(false))
                .andExpect(jsonPath("$.followerCount").value(0));
        mockMvc.perform(as(alice, get("/api/posts/following")))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    @DisplayName("プロフィール: 更新が反映され、ユーザーの投稿一覧にも本人の投稿だけが出る")
    void profileAndUserPosts() throws Exception {
        Session alice = register("alice");
        Session bob = register("bob");
        createPost(alice, "aliceの投稿");
        createPost(bob, "bobの投稿");

        mockMvc.perform(as(alice, put("/api/users/me")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"新しい名前\",\"bio\":\"自己紹介\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("新しい名前"))
                .andExpect(jsonPath("$.bio").value("自己紹介"));
        mockMvc.perform(as(alice, put("/api/users/me/avatar")).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"profileImageUrl\":\"https://example.com/a.png\"}"))
                .andExpect(jsonPath("$.profileImageUrl").value("https://example.com/a.png"));

        mockMvc.perform(as(bob, get("/api/users/alice")))
                .andExpect(jsonPath("$.displayName").value("新しい名前"));
        mockMvc.perform(as(bob, get("/api/users/alice/posts")))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].authorUsername").value("alice"));
        mockMvc.perform(as(bob, get("/api/users/ghost"))).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("ユーザー検索: username・表示名の部分一致（大文字小文字無視）で見つかる")
    void search() throws Exception {
        Session alice = register("alice");
        register("Alicia");
        register("bob");

        mockMvc.perform(as(alice, get("/api/users/search")).param("q", "ALI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(as(alice, get("/api/users/search")).param("q", "zzz"))
                .andExpect(jsonPath("$.length()").value(0));
    }
}
