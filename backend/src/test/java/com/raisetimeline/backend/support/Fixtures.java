package com.raisetimeline.backend.support;

import com.raisetimeline.backend.comment.Comment;
import com.raisetimeline.backend.comment.CommentMapper;
import com.raisetimeline.backend.post.Post;
import com.raisetimeline.backend.post.PostMapper;
import com.raisetimeline.backend.user.User;
import com.raisetimeline.backend.user.UserMapper;

/** Mapper テストで使うテストデータ作成ヘルパー。 */
public final class Fixtures {

    private Fixtures() {
    }

    public static User user(UserMapper mapper, String username) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(username + "@example.com");
        u.setPasswordHash("hash-" + username);
        u.setDisplayName(username + "の表示名");
        mapper.insert(u);
        return u;
    }

    public static Post post(PostMapper mapper, Long userId, String content) {
        Post p = new Post();
        p.setUserId(userId);
        p.setContent(content);
        mapper.insert(p);
        return p;
    }

    public static Comment comment(CommentMapper mapper, Long postId, Long userId, String content) {
        Comment c = new Comment();
        c.setPostId(postId);
        c.setUserId(userId);
        c.setContent(content);
        mapper.insert(c);
        return c;
    }
}
