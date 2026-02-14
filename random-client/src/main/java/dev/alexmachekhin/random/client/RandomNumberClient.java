package dev.alexmachekhin.random.client;

import dev.alexmachekhin.random.ErrorResponse;
import dev.alexmachekhin.random.RandomResponse;

import java.time.Duration;

import org.springframework.http.HttpStatusCode;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

public class RandomNumberClient {

    private final WebClient webClient;
    private final Duration timeout;
    private final int maxRetries;
    private final Duration minBackoff;

    private RandomNumberClient(Builder builder) {
        this.webClient = WebClient.builder()
                .baseUrl(builder.baseUrl)
                .build();
        this.timeout = builder.timeout;
        this.maxRetries = builder.maxRetries;
        this.minBackoff = builder.minBackoff;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Mono<RandomResponse> getRandomNumber() {
        return webClient.get()
                .uri("/api/random")
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response ->
                        response.bodyToMono(ErrorResponse.class)
                                .map(InvalidRequestException::new))
                .onStatus(HttpStatusCode::is5xxServerError, response ->
                        response.bodyToMono(String.class)
                                .defaultIfEmpty("Server error")
                                .map(body -> new ServiceUnavailableException(
                                        response.statusCode().value(), body)))
                .bodyToMono(RandomResponse.class)
                .timeout(timeout);
    }

    public RandomResponse getRandomNumberSync(int min, int max) {
        return getRandomNumber(min, max).block();
    }

    public RandomResponse getRandomNumberSync() {
        return getRandomNumber().block();
    }

    public Mono<RandomResponse> getRandomNumber(int min, int max) {
        Mono<RandomResponse> result = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/random")
                        .queryParam("min", min)
                        .queryParam("max", max)
                        .build())
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response ->
                        response.bodyToMono(ErrorResponse.class)
                                .map(InvalidRequestException::new))
                .onStatus(HttpStatusCode::is5xxServerError, response ->
                        response.bodyToMono(String.class)
                                .defaultIfEmpty("Server error")
                                .map(body -> new ServiceUnavailableException(
                                        response.statusCode().value(), body)))
                .bodyToMono(RandomResponse.class);

        if (maxRetries > 0) {
            result = result.retryWhen(Retry.backoff(maxRetries, minBackoff)
                    .filter(throwable -> throwable instanceof ServiceUnavailableException)
                    .onRetryExhaustedThrow((spec, signal) -> {
                        Throwable cause = signal.failure();
                        if (cause instanceof ServiceUnavailableException) {
                            return (ServiceUnavailableException) cause;
                        }
                        return new RuntimeException("Retries exhausted", cause);
                    }));
        }

        return result.timeout(timeout);
    }

    public static class Builder {

        private String baseUrl = "http://localhost:8080";
        private Duration timeout = Duration.ofSeconds(5);
        private int maxRetries = 3;
        private Duration minBackoff = Duration.ofMillis(100);

        private Builder() {
        }

        public Builder baseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
            return this;
        }

        public Builder timeout(Duration timeout) {
            this.timeout = timeout;
            return this;
        }

        public Builder maxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
            return this;
        }

        public Builder minBackoff(Duration minBackoff) {
            this.minBackoff = minBackoff;
            return this;
        }

        public RandomNumberClient build() {
            return new RandomNumberClient(this);
        }
    }
}
