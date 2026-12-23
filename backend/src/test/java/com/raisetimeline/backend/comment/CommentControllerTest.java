package com.raisetimeline.backend.comment;

import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.comment.dto.CommentResponse;
import com.raisetimeline.backend.comment.dto.CreateCommentRequest;
import com.raisetimeline.backend.common.PageResponse;
import com.raisetimeline.backend.exception.CommentNotFoundException;
import com.raisetimeline.backend.exception.ForbiddenException;
import com.raisetimeline.backend.exception.PostNotFoundException;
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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CommentController.class)
@ControllerTest
@DisplayName("CommentController")
class CommentControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtUtil jwtUtil;
    @MockitoBean CommentService commentService;

    private String auth() {
        return TestAuth.bearer(jwtUtil, 2L);
    }

    private CommentResponse comment(long id) {
        return new CommentResponse(id, "コメント" + id, LocalDateTime.of(2026, 1, 1, 0, 0), 2L, "hanako", "花子", null);
    }

    @Test
    @DisplayName("GET: コメント一覧を返す（page / size を Service に渡す）")
    void list() throws Exception {
        when(commentService.getComments(10L, 1, 5))
                .thenReturn(new PageResponse<>(List.of(comment(1), comment(2)), 1, 5, true));

        mockMvc.perform(get("/api/posts/10/comments").param("page", "1").param("size", "5")
                        .header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].authorUsername").value("hanako"))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    @DisplayName("GET: 投稿が存在しなければ 404")
    void listPostNotFound() throws Exception {
        when(commentService.getComments(10L, 0, 20)).thenThrow(new PostNotFoundException());

        mockMvc.perform(get("/api/posts/10/comments").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET: トークンなしは 401")
    void listUnauthorized() throws Exception {
        mockMvc.perform(get("/api/posts/10/comments")).andExpect(status().isUnauthorized());
        verifyNoInteractions(commentService);
    }

    @Test
    @DisplayName("POST: 201 で作成したコメントを返し、ユーザー ID はトークンから取得する")
    void create() throws Exception {
        when(commentService.createComment(10L, 2L, new CreateCommentRequest("応援してます"))).thenReturn(comment(7));

        mockMvc.perform(post("/api/posts/10/comments").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"応援してます\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    @DisplayName("POST: 空は 400、281 字は 400、投稿が存在しなければ 404")
    void createErrors() throws Exception {
        when(commentService.createComment(eq(99L), eq(2L), any())).thenThrow(new PostNotFoundException());

        mockMvc.perform(post("/api/posts/10/comments").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.content").value("コメントを入力してください"));
        mockMvc.perform(post("/api/posts/10/comments").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"" + "あ".repeat(281) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.content").value("コメントは280字以内で入力してください"));
        mockMvc.perform(post("/api/posts/99/comments").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST: トークンなしは 401")
    void createUnauthorized() throws Exception {
        mockMvc.perform(post("/api/posts/10/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"x\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("DELETE: 204 を返し、コメント ID とユーザー ID で削除を依頼する")
    void deleteOwnComment() throws Exception {
        mockMvc.perform(delete("/api/posts/10/comments/7").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNoContent());

        verify(commentService).deleteComment(7L, 2L);
    }

    @Test
    @DisplayName("DELETE: 他人のコメントは 403、存在しなければ 404")
    void deleteRejected() throws Exception {
        doThrow(new ForbiddenException()).when(commentService).deleteComment(7L, 2L);
        doThrow(new CommentNotFoundException()).when(commentService).deleteComment(8L, 2L);

        mockMvc.perform(delete("/api/posts/10/comments/7").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/posts/10/comments/8").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
    }
}
