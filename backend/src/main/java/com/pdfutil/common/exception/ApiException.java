package com.pdfutil.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class ApiException extends RuntimeException {
    private final String errorCode;
    private final HttpStatus status;

    public ApiException(String errorCode, String message, HttpStatus status) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    public static ApiException notFound(String message) {
        return new ApiException("NOT_FOUND", message, HttpStatus.NOT_FOUND);
    }

    public static ApiException forbidden(String message) {
        return new ApiException("FORBIDDEN", message, HttpStatus.FORBIDDEN);
    }

    public static ApiException badRequest(String errorCode, String message) {
        return new ApiException(errorCode, message, HttpStatus.BAD_REQUEST);
    }

    public static ApiException conflict(String errorCode, String message) {
        return new ApiException(errorCode, message, HttpStatus.CONFLICT);
    }

    public static ApiException tooManyRequests(String errorCode, String message) {
        return new ApiException(errorCode, message, HttpStatus.TOO_MANY_REQUESTS);
    }
}
