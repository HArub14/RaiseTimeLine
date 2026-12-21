package com.raisetimeline.backend;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** ./gradlew generateOpenApi で実行し、OpenAPI 仕様書をファイルに書き出す。 */
@Tag("openapi")
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT,
        properties = "APP_API_DOCS_ENABLED=true")
class OpenApiExportTest {

    @Test
    void exportOpenApi() throws Exception {
        Path output = Path.of(System.getProperty("openapi.output"));
        var request = HttpRequest.newBuilder(URI.create("http://localhost:8080/v3/api-docs.yaml")).build();

        try (var client = HttpClient.newHttpClient()) {
            var response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
            assertEquals(200, response.statusCode());
            Files.createDirectories(output.getParent());
            Files.write(output, response.body());
        }
    }
}
