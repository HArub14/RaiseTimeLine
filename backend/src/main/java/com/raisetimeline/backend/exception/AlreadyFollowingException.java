package com.raisetimeline.backend.exception;

public class AlreadyFollowingException extends RuntimeException {
    public AlreadyFollowingException() {
        super("すでにフォローしています");
    }
}
