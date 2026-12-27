package com.raisetimeline.backend.logging;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.logging.LoggingSystem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("prod プロファイルのログ形式")
class ProdLogFormatTest {

    /** ログ設定の読み込みだけが目的の、Bean を持たないアプリ。 */
    static class EmptyApplication {
    }

    @Test
    @DisplayName("1 行 1 件の JSON で、MDC と追加項目が含まれる")
    void writesJson() throws IOException {
        // Windows では開いたままのログを消せないため、@TempDir ではなく build 配下に出す
        Path file = Path.of("build/test-logs/prod.log");
        LoggingSystem logging = LoggingSystem.get(getClass().getClassLoader());
        // 他のテストで初期化済みだと読み直されないため、いったん解除する
        logging.cleanUp();
        try (var context = new SpringApplicationBuilder(EmptyApplication.class)
                .web(WebApplicationType.NONE)
                .profiles("prod")
                .run("--logging.file.name=" + file)) {
            MDC.put("requestId", "prod-format-check");
            LoggerFactory.getLogger(ProdLogFormatTest.class)
                    .atInfo().addKeyValue("event", "test.format.checked").log("format check");
        } finally {
            MDC.clear();
            logging.cleanUp(); // 後のテストで通常の設定を読み直せるようにする
        }

        String line = Files.readAllLines(file).stream()
                .filter(l -> l.contains("test.format.checked"))
                .reduce((first, second) -> second) // 追記されるので今回の行は最後
                .orElseThrow();

        assertThat(line).startsWith("{").endsWith("}")
                .contains("\"@timestamp\"", "\"level\":\"INFO\"", "\"message\":\"format check\"",
                        "\"requestId\":\"prod-format-check\"", "\"event\":\"test.format.checked\"",
                        "\"service\":\"raisetimeline-backend\"", "\"env\":\"prod\"");
    }
}
