package com.raisetimeline.backend.upload;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

/** S3 への通信は行わない（署名付き URL の生成はローカル計算のみ）。認証情報にはダミーを使う。 */
@DisplayName("PresignService")
class PresignServiceTest {

    private final PresignService service = new PresignService();

    @BeforeAll
    static void dummyCredentials() {
        System.setProperty("aws.accessKeyId", "test-access-key");
        System.setProperty("aws.secretAccessKey", "test-secret-key");
    }

    @AfterAll
    static void clearCredentials() {
        System.clearProperty("aws.accessKeyId");
        System.clearProperty("aws.secretAccessKey");
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "bucket", "test-bucket");
        ReflectionTestUtils.setField(service, "region", "ap-northeast-1");
        ReflectionTestUtils.setField(service, "expiryMinutes", 10);
    }

    @Test
    @DisplayName("フォルダ配下に UUID + 拡張子のキーで、画像 URL とアップロード URL を返す")
    void presign() {
        PresignService.PresignResult result = service.presign("posts", "photo.png", "image/png");

        assertThat(result.imageUrl())
                .matches("https://test-bucket\\.s3\\.ap-northeast-1\\.amazonaws\\.com/posts/[0-9a-f\\-]{36}\\.png");
        assertThat(result.uploadUrl()).startsWith("https://test-bucket.s3.ap-northeast-1.amazonaws.com/posts/");
        assertThat(result.uploadUrl()).contains("X-Amz-Signature=").contains("X-Amz-Expires=600");
    }

    @Test
    @DisplayName("拡張子は小文字に正規化され、拡張子がなければ付かない")
    void extension() {
        assertThat(service.presign("avatars", "IMG.JPG", "image/jpeg").imageUrl()).endsWith(".jpg");
        assertThat(service.presign("avatars", "noext", "image/png").imageUrl())
                .matches(".*/avatars/[0-9a-f\\-]{36}$");
    }

    @Test
    @DisplayName("呼ぶたびに異なるキーになる")
    void uniqueKeys() {
        String a = service.presign("posts", "a.png", "image/png").imageUrl();
        String b = service.presign("posts", "a.png", "image/png").imageUrl();

        assertThat(a).isNotEqualTo(b);
    }
}
