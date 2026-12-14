package com.raisetimeline.backend.exception;

public class UsernameAlreadyExistsException extends RuntimeException {
    public UsernameAlreadyExistsException() {
        super("このユーザー名はすでに使用されています");
    }
}
