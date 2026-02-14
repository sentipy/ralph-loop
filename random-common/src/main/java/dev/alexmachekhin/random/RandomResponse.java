package dev.alexmachekhin.random;

import java.time.Instant;

public record RandomResponse(int result, int min, int max, Instant timestamp) {
}
