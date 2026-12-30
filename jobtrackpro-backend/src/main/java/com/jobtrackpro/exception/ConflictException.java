package com.jobtrackpro.exception;

import org.springframework.http.HttpStatus;

/** 409: the request clashes with existing data (email already registered). */
public class ConflictException extends ApiException {
    public ConflictException(String message) {
        super(HttpStatus.CONFLICT, message);
    }
}
