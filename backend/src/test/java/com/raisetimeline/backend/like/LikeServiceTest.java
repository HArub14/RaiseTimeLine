package com.raisetimeline.backend.like;

import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.like.dto.LikeResponse;
import com.raisetimeline.backend.post.PostMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("LikeService")
class LikeServiceTest {

    @Mock LikeMapper likeMapper;
    @Mock PostMapper postMapper;
    @InjectMocks LikeService likeService;

    @Test
    @DisplayName("like: いいねを追加し、最新の件数と likedByMe=true を返す")
    void like() {
        when(postMapper.findOwnerById(1L)).thenReturn(9L);
        when(likeMapper.countByPostId(1L)).thenReturn(5L);
        when(likeMapper.existsByPostIdAndUserId(1L, 2L)).thenReturn(true);

        LikeResponse res = likeService.like(1L, 2L);

        verify(likeMapper).insert(1L, 2L);
        assertThat(res).isEqualTo(new LikeResponse(5, true));
    }

    @Test
    @DisplayName("like: 存在しない投稿には PostNotFoundException で何も保存しない")
    void likeMissingPost() {
        when(postMapper.findOwnerById(1L)).thenReturn(null);

        assertThatThrownBy(() -> likeService.like(1L, 2L)).isInstanceOf(PostNotFoundException.class);
        verifyNoInteractions(likeMapper);
    }

    @Test
    @DisplayName("unlike: いいねを削除し、最新の件数と likedByMe=false を返す")
    void unlike() {
        when(postMapper.findOwnerById(1L)).thenReturn(9L);
        when(likeMapper.countByPostId(1L)).thenReturn(4L);
        when(likeMapper.existsByPostIdAndUserId(1L, 2L)).thenReturn(false);

        LikeResponse res = likeService.unlike(1L, 2L);

        verify(likeMapper).delete(1L, 2L);
        assertThat(res).isEqualTo(new LikeResponse(4, false));
    }

    @Test
    @DisplayName("unlike: 存在しない投稿には PostNotFoundException で何も削除しない")
    void unlikeMissingPost() {
        when(postMapper.findOwnerById(1L)).thenReturn(null);

        assertThatThrownBy(() -> likeService.unlike(1L, 2L)).isInstanceOf(PostNotFoundException.class);
        verifyNoInteractions(likeMapper);
    }
}
