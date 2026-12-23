package com.raisetimeline.backend.follow;

import com.raisetimeline.backend.auth.jwt.JwtUtil;
import com.raisetimeline.backend.exception.AlreadyFollowingException;
import com.raisetimeline.backend.exception.SelfFollowException;
import com.raisetimeline.backend.exception.UserNotFoundException;
import com.raisetimeline.backend.follow.dto.FollowResponse;
import com.raisetimeline.backend.follow.dto.FollowUserResponse;
import com.raisetimeline.backend.support.ControllerTest;
import com.raisetimeline.backend.support.TestAuth;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FollowController.class)
@ControllerTest
@DisplayName("FollowController")
class FollowControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtUtil jwtUtil;
    @MockitoBean FollowService followService;

    private String auth() {
        return TestAuth.bearer(jwtUtil, 1L);
    }

    @Test
    @DisplayName("POST /{username}/follow: フォロー結果を返す")
    void follow() throws Exception {
        when(followService.follow(1L, "hanako")).thenReturn(new FollowResponse(true, 8));

        mockMvc.perform(post("/api/users/hanako/follow").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFollowing").value(true))
                .andExpect(jsonPath("$.followerCount").value(8));
    }

    @Test
    @DisplayName("POST /{username}/follow: 自分自身は 400、フォロー済みは 409、存在しないユーザーは 404")
    void followErrors() throws Exception {
        when(followService.follow(1L, "taro")).thenThrow(new SelfFollowException());
        when(followService.follow(1L, "hanako")).thenThrow(new AlreadyFollowingException());
        when(followService.follow(1L, "ghost")).thenThrow(new UserNotFoundException());

        mockMvc.perform(post("/api/users/taro/follow").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/api/users/hanako/follow").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isConflict());
        mockMvc.perform(post("/api/users/ghost/follow").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /{username}/follow: トークンなしは 401")
    void followUnauthorized() throws Exception {
        mockMvc.perform(post("/api/users/hanako/follow")).andExpect(status().isUnauthorized());
        verifyNoInteractions(followService);
    }

    @Test
    @DisplayName("DELETE /{username}/follow: フォロー解除結果を返す。存在しないユーザーは 404")
    void unfollow() throws Exception {
        when(followService.unfollow(1L, "hanako")).thenReturn(new FollowResponse(false, 7));
        when(followService.unfollow(1L, "ghost")).thenThrow(new UserNotFoundException());

        mockMvc.perform(delete("/api/users/hanako/follow").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isFollowing").value(false))
                .andExpect(jsonPath("$.followerCount").value(7));
        mockMvc.perform(delete("/api/users/ghost/follow").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /{username}/following: フォロー中ユーザー一覧を返す")
    void following() throws Exception {
        when(followService.getFollowing("hanako", 1L))
                .thenReturn(List.of(new FollowUserResponse(3L, "jiro", "次郎", null, true)));

        mockMvc.perform(get("/api/users/hanako/following").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].username").value("jiro"))
                .andExpect(jsonPath("$[0].isFollowing").value(true));
    }

    @Test
    @DisplayName("GET /{username}/followers: フォロワー一覧を返す。存在しないユーザーは 404")
    void followers() throws Exception {
        when(followService.getFollowers("hanako", 1L)).thenReturn(List.of());
        when(followService.getFollowers("ghost", 1L)).thenThrow(new UserNotFoundException());

        mockMvc.perform(get("/api/users/hanako/followers").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mockMvc.perform(get("/api/users/ghost/followers").header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isNotFound());
    }
}
