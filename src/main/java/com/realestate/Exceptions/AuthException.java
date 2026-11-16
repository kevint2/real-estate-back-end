package com.realestate.Exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Getter
public class AuthException extends ResponseStatusException {

    private final String field;

    public AuthException(HttpStatus status, String message, String field) {
        super(status, message);
        this.field = field;
    }

    public AuthException(HttpStatus status, String message) {
        super(status, message);
        this.field = null;
    }
}
