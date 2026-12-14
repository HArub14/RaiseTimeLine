package com.raisetimeline.backend.exception;

public class EmailAlreadyExistsException extends RuntimeException {
    public EmailAlreadyExistsException() {
        super("このメールアドレスはすでに登録されています");
    }
}
