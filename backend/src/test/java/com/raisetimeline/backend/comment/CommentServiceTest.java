package com.raisetimeline.backend.comment;

import com.raisetimeline.backend.comment.dto.CommentResponse;
import com.raisetimeline.backend.comment.dto.CreateCommentRequest;
import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.CommentNotFoundException;
import com.raisetimeline.backend.exception.ForbiddenException;
import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.post.PostMapper;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CommentService")
class CommentServiceTest {

    @Mock CommentMapper commentMapper;
    @Mock PostMapper postMapper;
    @InjectMocks CommentService commentService;

    private CommentRow row(long id) {
        CommentRow r = new CommentRow();
        r.setId(id);
        r.setContent("コメント" + id);
        r.setCreatedAt(LocalDateTime.of(2026, 1, 1, 0, 0));
        r.setAuthorId(2L);
        r.setAuthorUsername("hanako");
        r.setAuthorDisplayName("花子");
        r.setAuthorProfileImageUrl(null);
        return r;
    }

    @Test
    @DisplayName("createComment: 保存して、作成したコメントを返す")
    void create() {
        when(postMapper.findOwnerById(10L)).thenReturn(1L);
        doAnswer(inv -> {
            ((Comment) inv.getArgument(0)).setId(7L);
            return null;
        }).when(commentMapper).insert(any(Comment.class));
        when(commentMapper.findById(7L)).thenReturn(Optional.of(row(7)));

        CommentResponse res = commentService.createComment(10L, 2L, new CreateCommentRequest("応援してます"));

        ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
        verify(commentMapper).insert(captor.capture());
        assertThat(captor.getValue().getPostId()).isEqualTo(10L);
        assertThat(captor.getValue().getUserId()).isEqualTo(2L);
        assertThat(captor.getValue().getContent()).isEqualTo("応援してます");
        assertThat(res.id()).isEqualTo(7L);
        assertThat(res.authorUsername()).isEqualTo("hanako");
    }

    @Test
    @DisplayName("createComment: 投稿が存在しなければ PostNotFoundException で保存しない")
    void createOnMissingPost() {
        when(postMapper.findOwnerById(10L)).thenReturn(null);

        assertThatThrownBy(() -> commentService.createComment(10L, 2L, new CreateCommentRequest("x")))
                .isInstanceOf(PostNotFoundException.class);
        verify(commentMapper, never()).insert(any());
    }

    @Test
    @DisplayName("createComment: 保存直後に取得できなければ CommentNotFoundException")
    void createNotFoundAfterInsert() {
        when(postMapper.findOwnerById(10L)).thenReturn(1L);
        when(commentMapper.findById(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.createComment(10L, 2L, new CreateCommentRequest("x")))
                .isInstanceOf(CommentNotFoundException.class);
    }

    @Test
    @DisplayName("getComments: size+1 件で次ページの有無を判定し、size 件に切り詰める")
    void getCommentsHasNext() {
        when(postMapper.findOwnerById(10L)).thenReturn(1L);
        List<CommentRow> rows = new ArrayList<>(List.of(row(1), row(2), row(3)));
        when(commentMapper.findByPostId(10L, 3, 0)).thenReturn(rows);

        PageResponse<CommentResponse> page = commentService.getComments(10L, 0, 2);

        assertThat(page.content()).extracting(CommentResponse::id).containsExactly(1L, 2L);
        assertThat(page.hasNext()).isTrue();
    }

    @Test
    @DisplayName("getComments: offset は page * size、件数が size 以下なら hasNext=false")
    void getCommentsLastPage() {
        when(postMapper.findOwnerById(10L)).thenReturn(1L);
        when(commentMapper.findByPostId(10L, 21, 20)).thenReturn(List.of(row(1)));

        PageResponse<CommentResponse> page = commentService.getComments(10L, 1, 20);

        assertThat(page.content()).hasSize(1);
        assertThat(page.hasNext()).isFalse();
        assertThat(page.page()).isEqualTo(1);
    }

    @Test
    @DisplayName("getComments: 投稿が存在しなければ PostNotFoundException")
    void getCommentsMissingPost() {
        when(postMapper.findOwnerById(10L)).thenReturn(null);

        assertThatThrownBy(() -> commentService.getComments(10L, 0, 20))
                .isInstanceOf(PostNotFoundException.class);
        verifyNoInteractions(commentMapper);
    }

    @Test
    @DisplayName("deleteComment: 投稿者本人なら削除できる")
    void deleteByOwner() {
        when(commentMapper.findOwnerById(7L)).thenReturn(2L);

        commentService.deleteComment(7L, 2L);

        verify(commentMapper).delete(7L);
    }

    @Test
    @DisplayName("deleteComment: 他人のコメントは ForbiddenException")
    void deleteByOther() {
        when(commentMapper.findOwnerById(7L)).thenReturn(2L);

        assertThatThrownBy(() -> commentService.deleteComment(7L, 3L)).isInstanceOf(ForbiddenException.class);
        verify(commentMapper, never()).delete(any());
    }

    @Test
    @DisplayName("deleteComment: 存在しなければ CommentNotFoundException")
    void deleteMissing() {
        when(commentMapper.findOwnerById(7L)).thenReturn(null);

        assertThatThrownBy(() -> commentService.deleteComment(7L, 2L)).isInstanceOf(CommentNotFoundException.class);
        verify(commentMapper, never()).delete(any());
    }
}
