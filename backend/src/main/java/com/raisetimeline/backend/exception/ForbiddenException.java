package com.raisetimeline.backend.exception;

public class ForbiddenException extends RuntimeException {
    public ForbiddenException() {
        super("この操作を行う権限がありません");
    }
}
