package dev.alexmachekhin.random;

import java.time.Instant;

public record ErrorResponse(String message, int status, Instant timestamp) {
}
