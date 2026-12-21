package com.raisetimeline.backend.config;

import com.raisetimeline.backend.auth.AuthController;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Arrays;
import java.util.List;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";
    private static final String ERROR_SCHEMA = "ErrorResponse";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("RaiseTimeLine API")
                        .version("v1")
                        .description("RaiseTimeLine の REST API 使用書。"
                                + "認証 API 以外は、ログインで取得したアクセストークン（有効期限 15 分）が必要です。"))
                .servers(List.of(new Server().url("http://localhost:8080").description("ローカル開発環境")))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }

    /** 共通の 400 / 401 を補い、すべてのエラー応答の本文を同じ型にそろえる。 */
    @Bean
    public OperationCustomizer errorResponseCustomizer() {
        return (operation, handlerMethod) -> {
            var responses = operation.getResponses();

            boolean validated = Arrays.stream(handlerMethod.getMethodParameters())
                    .anyMatch(p -> p.hasParameterAnnotation(RequestBody.class)
                            && p.hasParameterAnnotation(jakarta.validation.Valid.class));
            if (validated && !responses.containsKey("400")) {
                responses.addApiResponse("400", new ApiResponse()
                        .description("入力値が不正（項目ごとの内容は errors に入る）"));
            }
            if (!AuthController.class.equals(handlerMethod.getBeanType()) && !responses.containsKey("401")) {
                responses.addApiResponse("401", new ApiResponse()
                        .description("未認証、またはトークンが無効・期限切れ"));
            }

            responses.forEach((code, response) -> {
                if (code.startsWith("4")) {
                    response.setContent(new Content().addMediaType("application/problem+json",
                            new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + ERROR_SCHEMA))));
                }
            });
            return operation;
        };
    }

    @Bean
    public OpenApiCustomizer errorSchemaCustomizer() {
        return openApi -> openApi.getComponents().addSchemas(ERROR_SCHEMA, new ObjectSchema()
                .description("エラー応答（RFC 9457 Problem Details）")
                .addProperty("status", new IntegerSchema().description("HTTP ステータスコード"))
                .addProperty("title", new StringSchema().description("ステータスの名称"))
                .addProperty("detail", new StringSchema().description("エラーの説明"))
                .addProperty("instance", new StringSchema().description("エラーが起きたパス"))
                .addProperty("errors", new MapSchema()
                        .additionalProperties(new StringSchema())
                        .description("入力エラー時のみ。項目名とメッセージ")));
    }
}
