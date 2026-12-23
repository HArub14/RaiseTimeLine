package com.raisetimeline.backend.post;

import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.ForbiddenException;
import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.post.dto.CreatePostRequest;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.post.dto.UpdatePostRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PostService")
class PostServiceTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 1, 1, 12, 0, 0);

    @Mock PostMapper postMapper;
    @InjectMocks PostService postService;

    private PostRow row(long id, LocalDateTime createdAt, LocalDateTime updatedAt) {
        PostRow r = new PostRow();
        r.setId(id);
        r.setContent("本文" + id);
        r.setCreatedAt(createdAt);
        r.setUpdatedAt(updatedAt);
        r.setImageUrl("https://example.com/" + id + ".png");
        r.setAuthorId(1L);
        r.setAuthorUsername("taro");
        r.setAuthorDisplayName("太郎");
        r.setAuthorProfileImageUrl("https://example.com/a.png");
        r.setCommentCount(2);
        r.setLikeCount(3);
        r.setLikedByMe(true);
        return r;
    }

    private List<PostRow> rows(int n) {
        List<PostRow> list = new ArrayList<>();
        for (int i = 1; i <= n; i++) list.add(row(i, T0, T0));
        return list;
    }

    @Test
    @DisplayName("createPost: 投稿を保存し、作成後の投稿をレスポンスに変換して返す")
    void createPost() {
        doAnswer(inv -> {
            ((Post) inv.getArgument(0)).setId(9L);
            return null;
        }).when(postMapper).insert(any(Post.class));
        when(postMapper.findById(9L, 1L)).thenReturn(Optional.of(row(9, T0, T0)));

        PostResponse res = postService.createPost(1L, new CreatePostRequest("こんにちは", "https://example.com/p.png"));

        ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
        verify(postMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getContent()).isEqualTo("こんにちは");
        assertThat(captor.getValue().getImageUrl()).isEqualTo("https://example.com/p.png");
        assertThat(res.id()).isEqualTo(9L);
        assertThat(res.authorUsername()).isEqualTo("taro");
        assertThat(res.commentCount()).isEqualTo(2);
        assertThat(res.likeCount()).isEqualTo(3);
        assertThat(res.likedByMe()).isTrue();
    }

    @Test
    @DisplayName("createPost: 作成直後に取得できなければ PostNotFoundException")
    void createPostNotFoundAfterInsert() {
        when(postMapper.findById(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> postService.createPost(1L, new CreatePostRequest("x", null)))
                .isInstanceOf(PostNotFoundException.class);
    }

    @Test
    @DisplayName("getTimeline: size+1 件取得して次ページの有無を判定し、size 件に切り詰める")
    void timelineHasNext() {
        when(postMapper.findAllTimeline(1L, 3, 0)).thenReturn(rows(3));   // size=2 に対し 3 件 → 次あり

        PageResponse<PostResponse> page = postService.getTimeline(1L, 0, 2);

        assertThat(page.content()).hasSize(2);
        assertThat(page.content()).extracting(PostResponse::id).containsExactly(1L, 2L);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.page()).isZero();
        assertThat(page.size()).isEqualTo(2);
    }

    @Test
    @DisplayName("getTimeline: ちょうど size 件なら hasNext=false")
    void timelineExactlyFull() {
        when(postMapper.findAllTimeline(1L, 3, 0)).thenReturn(rows(2));

        PageResponse<PostResponse> page = postService.getTimeline(1L, 0, 2);

        assertThat(page.content()).hasSize(2);
        assertThat(page.hasNext()).isFalse();
    }

    @Test
    @DisplayName("getTimeline: offset は page * size で計算される")
    void timelineOffset() {
        when(postMapper.findAllTimeline(1L, 21, 40)).thenReturn(List.of());

        PageResponse<PostResponse> page = postService.getTimeline(1L, 2, 20);

        assertThat(page.content()).isEmpty();
        assertThat(page.hasNext()).isFalse();
        verify(postMapper).findAllTimeline(1L, 21, 40);
    }

    @Test
    @DisplayName("getFollowingTimeline: フォロー中用の Mapper を使い、同じページング規則を適用する")
    void followingTimeline() {
        when(postMapper.findFollowingTimeline(1L, 11, 10)).thenReturn(rows(11));

        PageResponse<PostResponse> page = postService.getFollowingTimeline(1L, 1, 10);

        assertThat(page.content()).hasSize(10);
        assertThat(page.hasNext()).isTrue();
        verify(postMapper, never()).findAllTimeline(any(), anyInt(), anyInt());
    }

    @Test
    @DisplayName("edited: 更新日時が作成日時より 1 秒を超えて新しければ編集済み")
    void editedFlag() {
        when(postMapper.findAllTimeline(1L, 4, 0)).thenReturn(List.of(
                row(1, T0, T0),                    // 同時刻 → 未編集
                row(2, T0, T0.plusSeconds(1)),     // ちょうど 1 秒 → 未編集（境界）
                row(3, T0, T0.plusSeconds(2))));   // 2 秒 → 編集済み

        List<PostResponse> content = postService.getTimeline(1L, 0, 3).content();

        assertThat(content).extracting(PostResponse::edited).containsExactly(false, false, true);
    }

    @Test
    @DisplayName("updatePost: 投稿者本人なら本文を更新し、更新後の投稿を返す")
    void updatePostByOwner() {
        when(postMapper.findOwnerById(5L)).thenReturn(1L);
        when(postMapper.findById(5L, 1L)).thenReturn(Optional.of(row(5, T0, T0.plusMinutes(1))));

        PostResponse res = postService.updatePost(5L, 1L, new UpdatePostRequest("修正後"));

        verify(postMapper).update(5L, "修正後");
        assertThat(res.id()).isEqualTo(5L);
        assertThat(res.edited()).isTrue();
    }

    @Test
    @DisplayName("updatePost: 他人の投稿なら ForbiddenException で更新しない")
    void updatePostByOther() {
        when(postMapper.findOwnerById(5L)).thenReturn(2L);

        assertThatThrownBy(() -> postService.updatePost(5L, 1L, new UpdatePostRequest("x")))
                .isInstanceOf(ForbiddenException.class);
        verify(postMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("updatePost: 存在しない投稿なら PostNotFoundException")
    void updatePostNotFound() {
        when(postMapper.findOwnerById(5L)).thenReturn(null);

        assertThatThrownBy(() -> postService.updatePost(5L, 1L, new UpdatePostRequest("x")))
                .isInstanceOf(PostNotFoundException.class);
        verify(postMapper, never()).update(any(), any());
    }

    @Test
    @DisplayName("deletePost: 投稿者本人なら削除する")
    void deletePostByOwner() {
        when(postMapper.findOwnerById(5L)).thenReturn(1L);

        postService.deletePost(5L, 1L);

        verify(postMapper).delete(5L);
    }

    @Test
    @DisplayName("deletePost: 他人の投稿は ForbiddenException、存在しなければ PostNotFoundException で、どちらも削除しない")
    void deletePostRejected() {
        when(postMapper.findOwnerById(5L)).thenReturn(2L);
        when(postMapper.findOwnerById(6L)).thenReturn(null);

        assertThatThrownBy(() -> postService.deletePost(5L, 1L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> postService.deletePost(6L, 1L)).isInstanceOf(PostNotFoundException.class);
        verify(postMapper, never()).delete(any());
    }
}
