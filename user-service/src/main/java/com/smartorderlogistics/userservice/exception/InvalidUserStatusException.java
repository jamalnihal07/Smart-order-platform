package com.smartorderlogistics.userservice.exception;

public class InvalidUserStatusException extends RuntimeException {

    public InvalidUserStatusException(String message) {
        super(message);
    }
}