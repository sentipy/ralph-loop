package dev.alexmachekhin.random;

public record RandomRequest(int min, int max) {

    public RandomRequest {
        if (min >= max) {
            throw new IllegalArgumentException("min must be less than max");
        }
    }
}
