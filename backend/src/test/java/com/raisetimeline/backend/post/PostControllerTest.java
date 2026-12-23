package com.raisetimeline.backend.post;

import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.ForbiddenException;
import com.raisetimeline.backend.exception.PostNotFoundException;
import com.raisetimeline.backend.post.dto.CreatePostRequest;
import com.raisetimeline.backend.post.dto.PostResponse;
import com.raisetimeline.backend.post.dto.UpdatePostRequest;
import com.raisetimeline.backend.support.ControllerTest;
import com.raisetimeline.backend.support.TestAuth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PostController.class)
@ControllerTest
@DisplayName("PostController")
class PostControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtUtil jwtUtil;
    @MockitoBean PostService postService;

    private String auth() {
        return TestAuth.bearer(jwtUtil, 1L);
    }

    private PostResponse samplePost(long id) {
        return new PostResponse(id, "本文" + id, LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0),
                false, null, 1L, "taro", "太郎", null, 2, 3, true);
    }

    @Test
    @DisplayName("GET /api/posts: トークンがなければ 401")
    void timelineUnauthorized() throws Exception {
        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("認証が必要です"));
        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("GET /api/posts: 無効なトークンは 401")
    void timelineInvalidToken() throws Exception {
        mockMvc.perform(get("/api/posts").header(HttpHeaders.AUTHORIZATION, "Bearer invalid"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("トークンが無効または期限切れです"));
    }

    @Test
    @DisplayName("GET /api/posts: 既定の page=0, size=20 でタイムラインを返す")
    void timelineDefaults() throws Exception {
        when(postService.getTimeline(1L, 0, 20)).thenReturn(new PageResponse<>(List.of(samplePost(1), samplePost(2)), 0, 20, true));

        mockMvc.perform(get("/api/posts").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].authorUsername").value("taro"))
                .andExpect(jsonPath("$.content[0].likedByMe").value(true))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("GET /api/posts: page / size のクエリを Service に渡す")
    void timelineParams() throws Exception {
        when(postService.getTimeline(1L, 2, 5)).thenReturn(new PageResponse<>(List.of(), 2, 5, false));

        mockMvc.perform(get("/api/posts").param("page", "2").param("size", "5")
                        .header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(2));
        verify(postService).getTimeline(1L, 2, 5);
    }

    @Test
    @DisplayName("GET /api/posts/following: フォロー中タイムラインを返す")
    void followingTimeline() throws Exception {
        when(postService.getFollowingTimeline(1L, 0, 20)).thenReturn(new PageResponse<>(List.of(samplePost(3)), 0, 20, false));

        mockMvc.perform(get("/api/posts/following").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(3))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("POST /api/posts: 201 で作成した投稿を返し、ユーザー ID はトークンから取得する")
    void create() throws Exception {
        when(postService.createPost(eq(1L), any(CreatePostRequest.class))).thenReturn(samplePost(9));

        mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"こんにちは\",\"imageUrl\":\"https://example.com/p.png\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9));
        verify(postService).createPost(1L, new CreatePostRequest("こんにちは", "https://example.com/p.png"));
    }

    @Test
    @DisplayName("POST /api/posts: 空文字・空白のみは 400")
    void createBlank() throws Exception {
        mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.content").value("投稿内容を入力してください"));
        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("POST /api/posts: 280 字ちょうどは OK、281 字は 400")
    void createLengthBoundary() throws Exception {
        when(postService.createPost(eq(1L), any())).thenReturn(samplePost(9));

        mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + "あ".repeat(280) + "\"}"))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/posts").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + "あ".repeat(281) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.content").value("投稿は280文字以内で入力してください"));
    }

    @Test
    @DisplayName("POST /api/posts: トークンなしは 401")
    void createUnauthorized() throws Exception {
        mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("PUT /api/posts/{id}: トークンなしは 401")
    void updateUnauthorized() throws Exception {
        mockMvc.perform(put("/api/posts/5").contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("PUT /api/posts/{id}: 更新後の投稿を返す")
    void update() throws Exception {
        when(postService.updatePost(eq(5L), eq(1L), any(UpdatePostRequest.class))).thenReturn(samplePost(5));

        mockMvc.perform(put("/api/posts/5").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"修正\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
        verify(postService).updatePost(5L, 1L, new UpdatePostRequest("修正"));
    }

    @Test
    @DisplayName("PUT /api/posts/{id}: 他人の投稿は 403、存在しない投稿は 404")
    void updateForbiddenAndNotFound() throws Exception {
        when(postService.updatePost(eq(5L), eq(1L), any())).thenThrow(new ForbiddenException());
        when(postService.updatePost(eq(6L), eq(1L), any())).thenThrow(new PostNotFoundException());

        mockMvc.perform(put("/api/posts/5").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/posts/6").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT /api/posts/{id}: 本文が空なら 400")
    void updateBlank() throws Exception {
        mockMvc.perform(put("/api/posts/5").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("PUT /api/posts/{id}: ID が数値でなければ 400")
    void updateNonNumericId() throws Exception {
        mockMvc.perform(put("/api/posts/abc").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("DELETE /api/posts/{id}: 204 を返し、Service に削除を依頼する")
    void deleteOwnPost() throws Exception {
        mockMvc.perform(delete("/api/posts/5").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNoContent());

        verify(postService).deletePost(5L, 1L);
    }

    @Test
    @DisplayName("DELETE /api/posts/{id}: 他人の投稿は 403、存在しなければ 404")
    void deleteRejected() throws Exception {
        doThrow(new ForbiddenException()).when(postService).deletePost(5L, 1L);
        doThrow(new PostNotFoundException()).when(postService).deletePost(6L, 1L);

        mockMvc.perform(delete("/api/posts/5").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/posts/6").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /api/posts/{id}: トークンなしは 401")
    void deleteUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/posts/5")).andExpect(status().isUnauthorized());
        verifyNoInteractions(postService);
    }
}
