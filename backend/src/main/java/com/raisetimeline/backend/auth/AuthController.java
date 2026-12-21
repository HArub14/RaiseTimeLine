package com.raisetimeline.backend.auth;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import com.raisetimeline.backend.auth.dto.AuthResponse;
import com.raisetimeline.backend.auth.dto.LoginRequest;
import com.raisetimeline.backend.auth.dto.RefreshRequest;
import com.raisetimeline.backend.auth.dto.RegisterRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "認証", description = "ユーザー登録・ログイン・トークン管理（認証不要）")
@SecurityRequirements
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "ユーザー登録", description = "新規ユーザーを作成し、アクセストークンとリフレッシュトークンを返します。")
    @ApiResponse(responseCode = "409", description = "username または email が使用済み")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @Operation(summary = "ログイン", description = "メールアドレスとパスワードで認証します。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "メールアドレスまたはパスワードが違う")
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @Operation(summary = "トークン更新", description = "リフレッシュトークンから新しいトークンの組を発行します。使用したリフレッシュトークンは無効になります。")
    @ApiResponse(responseCode = "200", description = "OK", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "リフレッシュトークンが無効または期限切れ")
    @PostMapping("/refresh")
    public AuthResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.getRefreshToken());
    }

    @Operation(summary = "ログアウト", description = "リフレッシュトークンを無効にします。")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.getRefreshToken());
    }
}
