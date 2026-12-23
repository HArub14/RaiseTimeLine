package com.raisetimeline.backend.upload;

import com.raisetimeline.backend.auth.jwt.JwtUtil;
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

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PresignController.class)
@ControllerTest
@DisplayName("PresignController")
class PresignControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired JwtUtil jwtUtil;
    @MockitoBean PresignService presignService;

    private String body(String fileName, String contentType, String folder) {
        return "{\"fileName\":\"" + fileName + "\",\"contentType\":\"" + contentType + "\",\"folder\":\"" + folder + "\"}";
    }

    @Test
    @DisplayName("POST /presign: アップロード URL と画像 URL を返す")
    void presign() throws Exception {
        when(presignService.presign("posts", "a.png", "image/png"))
                .thenReturn(new PresignService.PresignResult("https://upload", "https://image"));

        mockMvc.perform(post("/api/upload/presign").header(HttpHeaders.AUTHORIZATION, TestAuth.bearer(jwtUtil, 1L))
                        .contentType(MediaType.APPLICATION_JSON).content(body("a.png", "image/png", "posts")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.uploadUrl").value("https://upload"))
                .andExpect(jsonPath("$.imageUrl").value("https://image"));
    }

    @Test
    @DisplayName("POST /presign: 画像以外の MIME タイプと許可外のフォルダは 400")
    void validation() throws Exception {
        String auth = TestAuth.bearer(jwtUtil, 1L);

        mockMvc.perform(post("/api/upload/presign").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body("a.exe", "application/x-msdownload", "posts")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.contentType").value("jpeg/png/gif/webp のみ対応しています"));
        mockMvc.perform(post("/api/upload/presign").header(HttpHeaders.AUTHORIZATION, auth)
                        .contentType(MediaType.APPLICATION_JSON).content(body("a.png", "image/png", "../secret")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.folder").value("folder は posts または avatars のみ"));
        verifyNoInteractions(presignService);
    }

    @Test
    @DisplayName("POST /presign: jpeg / png / gif / webp は許可される")
    void allowedTypes() throws Exception {
        when(presignService.presign(any(), any(), any())).thenReturn(new PresignService.PresignResult("u", "i"));
        String auth = TestAuth.bearer(jwtUtil, 1L);

        for (String type : new String[]{"image/jpeg", "image/png", "image/gif", "image/webp"}) {
            mockMvc.perform(post("/api/upload/presign").header(HttpHeaders.AUTHORIZATION, auth)
                            .contentType(MediaType.APPLICATION_JSON).content(body("a", type, "avatars")))
                    .andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("POST /presign: トークンなしは 401")
    void unauthorized() throws Exception {
        mockMvc.perform(post("/api/upload/presign").contentType(MediaType.APPLICATION_JSON)
                        .content(body("a.png", "image/png", "posts")))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(presignService);
    }
}
