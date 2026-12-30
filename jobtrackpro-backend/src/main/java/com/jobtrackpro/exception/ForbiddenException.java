package com.jobtrackpro.exception;

import org.springframework.http.HttpStatus;

/** 403: we know the caller, but the record belongs to someone else. */
public class ForbiddenException extends ApiException {
    public ForbiddenException(String message) {
        super(HttpStatus.FORBIDDEN, message);
    }
}
