package dev.alexmachekhin.random.client;

import dev.alexmachekhin.random.ErrorResponse;

public class InvalidRequestException extends RuntimeException {

    private final ErrorResponse errorResponse;

    public InvalidRequestException(ErrorResponse errorResponse) {
        super(errorResponse.message());
        this.errorResponse = errorResponse;
    }

    public ErrorResponse getErrorResponse() {
        return errorResponse;
    }
}
