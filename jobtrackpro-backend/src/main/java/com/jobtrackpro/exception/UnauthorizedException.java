package com.jobtrackpro.exception;

import org.springframework.http.HttpStatus;

/** 401: we do not know who the caller is (bad login, unknown account). */
public class UnauthorizedException extends ApiException {
    public UnauthorizedException(String message) {
        super(HttpStatus.UNAUTHORIZED, message);
    }
}
