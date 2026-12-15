package com.raisetimeline.backend.exception;

public class InvalidRefreshTokenException extends RuntimeException {
    public InvalidRefreshTokenException() {
        super("リフレッシュトークンが無効または期限切れです");
    }
}
