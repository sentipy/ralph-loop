package dev.alexmachekhin.random.client;

public class ServiceUnavailableException extends RuntimeException {

    private final int statusCode;

    public ServiceUnavailableException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
