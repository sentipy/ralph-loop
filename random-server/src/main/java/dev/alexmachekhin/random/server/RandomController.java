package dev.alexmachekhin.random.server;

import dev.alexmachekhin.random.RandomRequest;
import dev.alexmachekhin.random.RandomResponse;

import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
public class RandomController {

    private final RandomProperties properties;
    private final Counter requestCounter;

    public RandomController(RandomProperties properties, MeterRegistry meterRegistry) {
        this.properties = properties;
        this.requestCounter = Counter.builder("random.requests.total")
                .description("Total number of random number requests")
                .register(meterRegistry);
    }

    @GetMapping("/api/random")
    public Mono<RandomResponse> getRandom(
            @RequestParam(required = false) Integer min,
            @RequestParam(required = false) Integer max) {
        int effectiveMin = min != null ? min : properties.defaultMin();
        int effectiveMax = max != null ? max : properties.defaultMax();
        var request = new RandomRequest(effectiveMin, effectiveMax);
        int result = ThreadLocalRandom.current().nextInt(request.min(), request.max() + 1);
        requestCounter.increment();
        return Mono.just(new RandomResponse(result, request.min(), request.max(), Instant.now()));
    }
}
