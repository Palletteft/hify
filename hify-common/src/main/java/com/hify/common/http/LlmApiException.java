package com.hify.common.http;

import lombok.Getter;

@Getter
public class LlmApiException extends RuntimeException {

    private final ErrorType errorType;
    private final int statusCode;
    private final String url;

    public LlmApiException(ErrorType errorType, String message) {
        super(message);
        this.errorType = errorType;
        this.statusCode = 0;
        this.url = null;
    }

    public LlmApiException(ErrorType errorType, int statusCode, String url, String message) {
        super(message);
        this.errorType = errorType;
        this.statusCode = statusCode;
        this.url = url;
    }

    public enum ErrorType {
        TIMEOUT,
        AUTH_FAILED,
        RATE_LIMITED,
        CONNECTION_ERROR,
        SERVER_ERROR,
    }
}
