package com.raisetimeline.backend.validation;

import com.raisetimeline.backend.auth.dto.LoginRequest;
import com.raisetimeline.backend.auth.dto.RefreshRequest;
import com.raisetimeline.backend.auth.dto.RegisterRequest;
import com.raisetimeline.backend.comment.dto.CreateCommentRequest;
import com.raisetimeline.backend.post.dto.CreatePostRequest;
import com.raisetimeline.backend.post.dto.UpdatePostRequest;
import com.raisetimeline.backend.upload.dto.PresignRequest;
import com.raisetimeline.backend.user.dto.UpdateProfileRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * リクエスト DTO の入力検証を、同値分割 + 境界値分析で網羅する（ブラックボックス）。
 * Spring を起動せず Bean Validation だけで確認するので高速。
 * 各テストは「有効」「無効」の代表値と、境界（min-1, min, max, max+1）を表で持つ。
 */
class RequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static String repeat(String s, int n) {
        return s.repeat(n);
    }

    private static boolean hasViolationOn(Object target, String field) {
        return validator.validate(target).stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals(field));
    }

    private static RegisterRequest register(String username, String displayName, String email, String password) {
        RegisterRequest r = new RegisterRequest();
        r.setUsername(username);
        r.setDisplayName(displayName);
        r.setEmail(email);
        r.setPassword(password);
        return r;
    }

    private static RegisterRequest validRegister() {
        return register("taro_1", "太郎", "taro@example.com", "password1");
    }

    // ------------------------------------------------------------------ register

    @Nested
    @DisplayName("RegisterRequest")
    class Register {

        @Test
        void validRequestHasNoViolation() {
            assertThat(validator.validate(validRegister())).isEmpty();
        }

        static Stream<Arguments> usernameCases() {
            return Stream.of(
                    Arguments.of("2 文字（下限 -1）", "ab", false),
                    Arguments.of("3 文字（下限）", "abc", true),
                    Arguments.of("4 文字", "abcd", true),
                    Arguments.of("50 文字（上限）", repeat("a", 50), true),
                    Arguments.of("51 文字（上限 +1）", repeat("a", 51), false),
                    Arguments.of("英数字とアンダースコア", "Az09_", true),
                    Arguments.of("アンダースコアのみ", "___", true),
                    Arguments.of("ハイフンを含む", "ta-ro", false),
                    Arguments.of("空白を含む", "ta ro", false),
                    Arguments.of("@ を含む", "ta@ro", false),
                    Arguments.of("日本語", "たろう", false),
                    Arguments.of("全角英数字", "ａｂｃ", false),
                    Arguments.of("ドットを含む", "ta.ro", false),
                    Arguments.of("空文字", "", false),
                    Arguments.of("空白のみ", "   ", false),
                    Arguments.of("null", null, false)
            );
        }

        @ParameterizedTest(name = "username: {0}")
        @MethodSource("usernameCases")
        void username(String label, String value, boolean valid) {
            RegisterRequest r = validRegister();
            r.setUsername(value);
            assertThat(hasViolationOn(r, "username")).isEqualTo(!valid);
        }

        static Stream<Arguments> displayNameCases() {
            return Stream.of(
                    Arguments.of("1 文字（下限）", "あ", true),
                    Arguments.of("100 文字（上限）", repeat("あ", 100), true),
                    Arguments.of("101 文字（上限 +1）", repeat("あ", 101), false),
                    Arguments.of("空文字", "", false),
                    Arguments.of("空白のみ", "  ", false),
                    Arguments.of("null", null, false)
            );
        }

        @ParameterizedTest(name = "displayName: {0}")
        @MethodSource("displayNameCases")
        void displayName(String label, String value, boolean valid) {
            RegisterRequest r = validRegister();
            r.setDisplayName(value);
            assertThat(hasViolationOn(r, "displayName")).isEqualTo(!valid);
        }

        static Stream<Arguments> emailCases() {
            String local = repeat("a", 64);
            return Stream.of(
                    Arguments.of("通常の形式", "taro@example.com", true),
                    Arguments.of("プラスアドレス", "taro+tag@example.com", true),
                    Arguments.of("@ なし", "taro.example.com", false),
                    Arguments.of("ローカル部なし", "@example.com", false),
                    Arguments.of("ドメインなし", "taro@", false),
                    Arguments.of("空白を含む", "ta ro@example.com", false),
                    Arguments.of("255 文字（上限）", local + "@" + repeat("b", 63) + "." + repeat("c", 63) + "." + repeat("d", 58) + ".com", true),
                    Arguments.of("256 文字（上限 +1）", local + "@" + repeat("b", 63) + "." + repeat("c", 63) + "." + repeat("d", 59) + ".com", false),
                    Arguments.of("空文字", "", false),
                    Arguments.of("空白のみ", " ", false),
                    Arguments.of("null", null, false)
            );
        }

        @ParameterizedTest(name = "email: {0}")
        @MethodSource("emailCases")
        void email(String label, String value, boolean valid) {
            RegisterRequest r = validRegister();
            r.setEmail(value);
            assertThat(hasViolationOn(r, "email")).isEqualTo(!valid);
        }

        static Stream<Arguments> passwordCases() {
            return Stream.of(
                    Arguments.of("7 文字（下限 -1）", repeat("p", 7), false),
                    Arguments.of("8 文字（下限）", repeat("p", 8), true),
                    Arguments.of("128 文字（上限）", repeat("p", 128), true),
                    Arguments.of("129 文字（上限 +1）", repeat("p", 129), false),
                    Arguments.of("記号・日本語を含む", "パスワード!#12345", true),
                    Arguments.of("空文字", "", false),
                    Arguments.of("空白 8 文字のみ", repeat(" ", 8), false),
                    Arguments.of("null", null, false)
            );
        }

        @ParameterizedTest(name = "password: {0}")
        @MethodSource("passwordCases")
        void password(String label, String value, boolean valid) {
            RegisterRequest r = validRegister();
            r.setPassword(value);
            assertThat(hasViolationOn(r, "password")).isEqualTo(!valid);
        }
    }

    // ------------------------------------------------------------------ login / refresh

    @Nested
    @DisplayName("LoginRequest / RefreshRequest")
    class LoginAndRefresh {

        private LoginRequest login(String email, String password) {
            LoginRequest r = new LoginRequest();
            r.setEmail(email);
            r.setPassword(password);
            return r;
        }

        @ParameterizedTest(name = "login email 無効: [{0}]")
        @ValueSource(strings = {"", "  ", "not-an-email", "a@"})
        @NullSource
        void loginInvalidEmail(String email) {
            assertThat(hasViolationOn(login(email, "x"), "email")).isTrue();
        }

        @ParameterizedTest(name = "login password 無効: [{0}]")
        @ValueSource(strings = {"", "   "})
        @NullSource
        void loginBlankPassword(String password) {
            assertThat(hasViolationOn(login("a@example.com", password), "password")).isTrue();
        }

        @Test
        void loginPasswordLengthIsNotCheckedAtLogin() {
            // ログインでは長さを検証しない（登録時の 8 文字未満でも形式上は通る）
            assertThat(validator.validate(login("a@example.com", "x"))).isEmpty();
        }

        @ParameterizedTest(name = "refreshToken 無効: [{0}]")
        @ValueSource(strings = {"", "   "})
        @NullSource
        void refreshTokenBlank(String token) {
            RefreshRequest r = new RefreshRequest();
            r.setRefreshToken(token);
            assertThat(hasViolationOn(r, "refreshToken")).isTrue();
        }

        @Test
        void refreshTokenPresentIsValid() {
            RefreshRequest r = new RefreshRequest();
            r.setRefreshToken("abc");
            assertThat(validator.validate(r)).isEmpty();
        }
    }

    // ------------------------------------------------------------------ 投稿・コメント（280 字）

    static Stream<Arguments> text280Cases() {
        return Stream.of(
                Arguments.of("1 文字（下限）", "あ", true),
                Arguments.of("279 文字", repeat("あ", 279), true),
                Arguments.of("280 文字（上限）", repeat("あ", 280), true),
                Arguments.of("281 文字（上限 +1）", repeat("あ", 281), false),
                Arguments.of("改行を含む短文", "1行目\n2行目", true),
                Arguments.of("前後に空白がある文字列", "  a  ", true),
                // Bean Validation は UTF-16 のコード単位で数える。絵文字（サロゲートペア）は 1 文字で 2 と数えられる
                Arguments.of("絵文字 140 個（= 280 コード単位）", repeat("😀", 140), true),
                Arguments.of("絵文字 141 個（= 282 コード単位）", repeat("😀", 141), false),
                Arguments.of("空文字", "", false),
                Arguments.of("半角空白のみ", "   ", false),
                Arguments.of("全角空白のみ", "　　", false),
                Arguments.of("改行のみ", "\n\n", false),
                Arguments.of("null", null, false)
        );
    }

    @Nested
    @DisplayName("CreatePostRequest / UpdatePostRequest / CreateCommentRequest")
    class Text280 {

        @ParameterizedTest(name = "投稿作成 content: {0}")
        @MethodSource("com.raisetimeline.backend.validation.RequestValidationTest#text280Cases")
        void createPost(String label, String value, boolean valid) {
            assertThat(hasViolationOn(new CreatePostRequest(value, null), "content")).isEqualTo(!valid);
        }

        @ParameterizedTest(name = "投稿更新 content: {0}")
        @MethodSource("com.raisetimeline.backend.validation.RequestValidationTest#text280Cases")
        void updatePost(String label, String value, boolean valid) {
            assertThat(hasViolationOn(new UpdatePostRequest(value), "content")).isEqualTo(!valid);
        }

        @ParameterizedTest(name = "コメント content: {0}")
        @MethodSource("com.raisetimeline.backend.validation.RequestValidationTest#text280Cases")
        void createComment(String label, String value, boolean valid) {
            assertThat(hasViolationOn(new CreateCommentRequest(value), "content")).isEqualTo(!valid);
        }

        @Test
        @DisplayName("imageUrl は任意（null・空文字でも検証エラーにならない）")
        void imageUrlIsOptional() {
            assertThat(validator.validate(new CreatePostRequest("本文", null))).isEmpty();
            assertThat(validator.validate(new CreatePostRequest("本文", ""))).isEmpty();
        }
    }

    // ------------------------------------------------------------------ プロフィール

    @Nested
    @DisplayName("UpdateProfileRequest")
    class Profile {

        static Stream<Arguments> displayNameCases() {
            return Stream.of(
                    Arguments.of("1 文字", "あ", true),
                    Arguments.of("100 文字（上限）", repeat("あ", 100), true),
                    Arguments.of("101 文字（上限 +1）", repeat("あ", 101), false),
                    Arguments.of("空文字", "", false),
                    Arguments.of("空白のみ", " ", false),
                    Arguments.of("null", null, false)
            );
        }

        @ParameterizedTest(name = "displayName: {0}")
        @MethodSource("displayNameCases")
        void displayName(String label, String value, boolean valid) {
            assertThat(hasViolationOn(new UpdateProfileRequest(value, null), "displayName")).isEqualTo(!valid);
        }

        static Stream<Arguments> bioCases() {
            return Stream.of(
                    Arguments.of("null（任意）", null, true),
                    Arguments.of("空文字（任意）", "", true),
                    Arguments.of("159 文字", repeat("あ", 159), true),
                    Arguments.of("160 文字（上限）", repeat("あ", 160), true),
                    Arguments.of("161 文字（上限 +1）", repeat("あ", 161), false),
                    Arguments.of("空白のみでも許可", "   ", true)
            );
        }

        @ParameterizedTest(name = "bio: {0}")
        @MethodSource("bioCases")
        void bio(String label, String value, boolean valid) {
            assertThat(hasViolationOn(new UpdateProfileRequest("太郎", value), "bio")).isEqualTo(!valid);
        }
    }

    // ------------------------------------------------------------------ 画像アップロード

    @Nested
    @DisplayName("PresignRequest")
    class Presign {

        @ParameterizedTest(name = "contentType 有効: {0}")
        @ValueSource(strings = {"image/jpeg", "image/png", "image/gif", "image/webp"})
        void contentTypeValid(String type) {
            assertThat(hasViolationOn(new PresignRequest("a.png", type, "posts"), "contentType")).isFalse();
        }

        @ParameterizedTest(name = "contentType 無効: [{0}]")
        @ValueSource(strings = {"image/svg+xml", "image/bmp", "application/pdf", "text/html",
                "IMAGE/PNG", "image/png ", " image/png", "image/jpeg;charset=utf-8", "image/", "png", ""})
        @NullSource
        void contentTypeInvalid(String type) {
            assertThat(hasViolationOn(new PresignRequest("a.png", type, "posts"), "contentType")).isTrue();
        }

        @ParameterizedTest(name = "folder 有効: {0}")
        @ValueSource(strings = {"posts", "avatars"})
        void folderValid(String folder) {
            assertThat(hasViolationOn(new PresignRequest("a.png", "image/png", folder), "folder")).isFalse();
        }

        @ParameterizedTest(name = "folder 無効: [{0}]")
        @ValueSource(strings = {"post", "avatar", "Posts", "posts/", "../posts", "posts|avatars", "other", "", "  "})
        @NullSource
        void folderInvalid(String folder) {
            assertThat(hasViolationOn(new PresignRequest("a.png", "image/png", folder), "folder")).isTrue();
        }

        @ParameterizedTest(name = "fileName 無効: [{0}]")
        @ValueSource(strings = {"", "  "})
        @NullSource
        void fileNameBlank(String name) {
            assertThat(hasViolationOn(new PresignRequest(name, "image/png", "posts"), "fileName")).isTrue();
        }

        @Test
        void allValidHasNoViolation() {
            assertThat(validator.validate(new PresignRequest("a.png", "image/png", "avatars"))).isEmpty();
        }
    }
}
