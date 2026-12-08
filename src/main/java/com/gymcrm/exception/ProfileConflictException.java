package com.gymcrm.exception;

public class ProfileConflictException extends IllegalStateException {

    public ProfileConflictException(String message) {
        super(message);
    }
}