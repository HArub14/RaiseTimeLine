package com.raisetimeline.backend.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.http.HttpMethod;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GlobalExceptionHandler の全 @ExceptionHandler を、例外 → HTTP ステータスの表として検証する（ホワイトボックス：全ハンドラの網羅）。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    record Case(String name, Function<GlobalExceptionHandler, ProblemDetail> call, HttpStatus status) {
        @Override
        public String toString() {
            return name;
        }
    }

    static Stream<Arguments> mappings() {
        return Stream.of(
                new Case("UsernameAlreadyExists → 409", h -> h.handleUsernameConflict(new UsernameAlreadyExistsException()), HttpStatus.CONFLICT),
                new Case("EmailAlreadyExists → 409", h -> h.handleEmailConflict(new EmailAlreadyExistsException()), HttpStatus.CONFLICT),
                new Case("BadCredentials → 401", h -> h.handleBadCredentials(new BadCredentialsException("bad")), HttpStatus.UNAUTHORIZED),
                new Case("InvalidRefreshToken → 401", h -> h.handleInvalidRefreshToken(new InvalidRefreshTokenException()), HttpStatus.UNAUTHORIZED),
                new Case("PostNotFound → 404", h -> h.handlePostNotFound(new PostNotFoundException()), HttpStatus.NOT_FOUND),
                new Case("CommentNotFound → 404", h -> h.handleCommentNotFound(new CommentNotFoundException()), HttpStatus.NOT_FOUND),
                new Case("UserNotFound → 404", h -> h.handleUserNotFound(new UserNotFoundException()), HttpStatus.NOT_FOUND),
                new Case("SelfFollow → 400", h -> h.handleSelfFollow(new SelfFollowException()), HttpStatus.BAD_REQUEST),
                new Case("AlreadyFollowing → 409", h -> h.handleAlreadyFollowing(new AlreadyFollowingException()), HttpStatus.CONFLICT),
                new Case("Forbidden → 403", h -> h.handleForbidden(new ForbiddenException()), HttpStatus.FORBIDDEN),
                new Case("DataIntegrityViolation → 409", h -> h.handleDataIntegrity(new DataIntegrityViolationException("x")), HttpStatus.CONFLICT),
                new Case("HttpMessageNotReadable → 400", h -> h.handleMessageNotReadable(new HttpMessageNotReadableException("x", (org.springframework.http.HttpInputMessage) null)), HttpStatus.BAD_REQUEST),
                new Case("MethodArgumentTypeMismatch → 400", h -> h.handleTypeMismatch(new org.springframework.web.method.annotation.MethodArgumentTypeMismatchException("abc", Long.class, "id", null, null)), HttpStatus.BAD_REQUEST),
                new Case("MissingServletRequestParameter → 400", h -> h.handleMissingParameter(new org.springframework.web.bind.MissingServletRequestParameterException("q", "String")), HttpStatus.BAD_REQUEST),
                new Case("NoResourceFound → 404", h -> h.handleNoResourceFound(new NoResourceFoundException(HttpMethod.GET, "/nothing", "nothing")), HttpStatus.NOT_FOUND),
                new Case("想定外の Exception → 500", h -> h.handleUnexpected(new RuntimeException("boom")), HttpStatus.INTERNAL_SERVER_ERROR)
        ).map(Arguments::of);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("mappings")
    void mapsExceptionToStatus(Case c) {
        ProblemDetail pd = c.call().apply(handler);

        assertThat(pd.getStatus()).isEqualTo(c.status().value());
    }

    @Test
    @DisplayName("想定外の例外は内部情報（例外メッセージ）を応答に出さない")
    void unexpectedDoesNotLeakInternalMessage() {
        ProblemDetail pd = handler.handleUnexpected(new RuntimeException("jdbc:postgresql://secret-host/db password=xyz"));

        assertThat(pd.getDetail()).doesNotContain("secret-host", "password");
    }

    @Test
    @DisplayName("DB 制約違反は制約名や SQL を応答に出さない")
    void dataIntegrityDoesNotLeakSql() {
        ProblemDetail pd = handler.handleDataIntegrity(new DataIntegrityViolationException("duplicate key uq_follows INSERT INTO follows"));

        assertThat(pd.getDetail()).doesNotContain("uq_follows", "INSERT");
    }

    // --- バリデーションエラー（MethodArgumentNotValidException）の分岐 ---

    private MethodArgumentNotValidException validationError(FieldError... errors) throws NoSuchMethodException {
        BeanPropertyBindingResult result = new BeanPropertyBindingResult(new Object(), "target");
        for (FieldError e : errors) {
            result.addError(e);
        }
        MethodParameter parameter = new MethodParameter(Object.class.getMethod("toString"), -1);
        return new MethodArgumentNotValidException(parameter, result);
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> errorsOf(ProblemDetail pd) {
        return (Map<String, String>) pd.getProperties().get("errors");
    }

    @Test
    @DisplayName("バリデーション: フィールド名 → メッセージの Map を返し、400 になる")
    void validationFieldErrors() throws Exception {
        ProblemDetail pd = handler.handleValidation(validationError(
                new FieldError("target", "username", "ユーザー名が不正"),
                new FieldError("target", "email", "メールが不正")));

        assertThat(pd.getStatus()).isEqualTo(400);
        assertThat(errorsOf(pd)).containsExactlyInAnyOrderEntriesOf(
                Map.of("username", "ユーザー名が不正", "email", "メールが不正"));
    }

    @Test
    @DisplayName("バリデーション: 同じフィールドに複数のエラーがあっても最初のメッセージだけを返す（500 にならない）")
    void validationDuplicateFieldKeepsFirst() throws Exception {
        ProblemDetail pd = handler.handleValidation(validationError(
                new FieldError("target", "content", "1 つ目"),
                new FieldError("target", "content", "2 つ目")));

        assertThat(errorsOf(pd)).containsExactlyEntriesOf(Map.of("content", "1 つ目"));
    }

    @Test
    @DisplayName("バリデーション: メッセージが null のときは \"Invalid value\" を使う")
    void validationNullMessageFallsBack() throws Exception {
        FieldError noMessage = new FieldError("target", "field", null, false, null, null, null);

        ProblemDetail pd = handler.handleValidation(validationError(noMessage));

        assertThat(errorsOf(pd)).containsEntry("field", "Invalid value");
    }
}
