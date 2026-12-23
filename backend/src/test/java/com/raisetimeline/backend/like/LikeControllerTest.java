package com.raisetimeline.backend.like;

import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.like.dto.LikeResponse;
import com.raisetimeline.backend.support.ControllerTest;
import com.raisetimeline.backend.support.TestAuth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LikeController.class)
@ControllerTest
@DisplayName("LikeController")
class LikeControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtUtil jwtUtil;
    @MockitoBean LikeService likeService;

    private String auth() {
        return TestAuth.bearer(jwtUtil, 2L);
    }

    @Test
    @DisplayName("POST: 201 でいいね数と likedByMe を返す")
    void like() throws Exception {
        when(likeService.like(1L, 2L)).thenReturn(new LikeResponse(5, true));

        mockMvc.perform(post("/api/posts/1/likes").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.likeCount").value(5))
                .andExpect(jsonPath("$.likedByMe").value(true));
    }

    @Test
    @DisplayName("POST: 投稿が存在しなければ 404、トークンなしは 401")
    void likeErrors() throws Exception {
        when(likeService.like(99L, 2L)).thenThrow(new PostNotFoundException());

        mockMvc.perform(post("/api/posts/99/likes").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/posts/1/likes")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("DELETE: 200 でいいね数と likedByMe=false を返す")
    void unlike() throws Exception {
        when(likeService.unlike(1L, 2L)).thenReturn(new LikeResponse(4, false));

        mockMvc.perform(delete("/api/posts/1/likes").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.likeCount").value(4))
                .andExpect(jsonPath("$.likedByMe").value(false));
    }

    @Test
    @DisplayName("DELETE: 投稿が存在しなければ 404、トークンなしは 401")
    void unlikeErrors() throws Exception {
        when(likeService.unlike(99L, 2L)).thenThrow(new PostNotFoundException());

        mockMvc.perform(delete("/api/posts/99/likes").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/posts/1/likes")).andExpect(status().isUnauthorized());
        verify(likeService, never()).unlike(1L, 2L);
    }
}
