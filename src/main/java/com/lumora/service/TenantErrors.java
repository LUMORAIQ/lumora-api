package com.lumora.service;

import static org.springframework.http.HttpStatus.*;

import org.springframework.web.server.ResponseStatusException;

public final class TenantErrors {
    private TenantErrors() {}

    public static ResponseStatusException missing() {
        return new ResponseStatusException(NOT_FOUND, "Resource not found");
    }

    public static ResponseStatusException invalid(String message) {
        return new ResponseStatusException(BAD_REQUEST, message);
    }

    public static ResponseStatusException forbidden(String message) {
        return new ResponseStatusException(FORBIDDEN, message);
    }
}
