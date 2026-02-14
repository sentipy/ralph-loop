package dev.alexmachekhin.random.server;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
@AutoConfigureWebTestClient
class RandomControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void shouldReturnRandomNumberWithinRange() {
        webTestClient.get()
                .uri("/api/random?min=1&max=10")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.result").isNumber()
                .jsonPath("$.min").isEqualTo(1)
                .jsonPath("$.max").isEqualTo(10)
                .jsonPath("$.timestamp").isNotEmpty();
    }

    @Test
    void shouldReturnResultWithinRequestedRange() {
        for (int i = 0; i < 50; i++) {
            webTestClient.get()
                    .uri("/api/random?min=5&max=15")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.result").value(val -> {
                        int result = ((Number) val).intValue();
                        assert result >= 5 && result <= 15
                                : "Result " + result + " not in range [5, 15]";
                    });
        }
    }

    @Test
    void shouldUseDefaultMinWhenMinIsMissing() {
        webTestClient.get()
                .uri("/api/random?max=10")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.min").isEqualTo(1)
                .jsonPath("$.max").isEqualTo(10)
                .jsonPath("$.result").value(val -> {
                    int result = ((Number) val).intValue();
                    assert result >= 1 && result <= 10
                            : "Result " + result + " not in range [1, 10]";
                });
    }

    @Test
    void shouldUseDefaultMaxWhenMaxIsMissing() {
        webTestClient.get()
                .uri("/api/random?min=1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.min").isEqualTo(1)
                .jsonPath("$.max").isEqualTo(100)
                .jsonPath("$.result").value(val -> {
                    int result = ((Number) val).intValue();
                    assert result >= 1 && result <= 100
                            : "Result " + result + " not in range [1, 100]";
                });
    }

    @Test
    void shouldUseAllDefaultsWhenBothParametersMissing() {
        webTestClient.get()
                .uri("/api/random")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.min").isEqualTo(1)
                .jsonPath("$.max").isEqualTo(100)
                .jsonPath("$.result").value(val -> {
                    int result = ((Number) val).intValue();
                    assert result >= 1 && result <= 100
                            : "Result " + result + " not in range [1, 100]";
                });
    }

    @Test
    void shouldReturn400WhenMinGreaterThanMax() {
        webTestClient.get()
                .uri("/api/random?min=10&max=5")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("min must be less than max")
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.timestamp").isNotEmpty();
    }

    @Test
    void shouldReturn400WhenMinEqualsMax() {
        webTestClient.get()
                .uri("/api/random?min=5&max=5")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo("min must be less than max")
                .jsonPath("$.status").isEqualTo(400);
    }

    @Test
    void shouldReturn400ForNonIntegerMin() {
        webTestClient.get()
                .uri("/api/random?min=abc&max=10")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isNotEmpty()
                .jsonPath("$.status").isEqualTo(400);
    }

    @Test
    void shouldReturn400ForNonIntegerMax() {
        webTestClient.get()
                .uri("/api/random?min=1&max=xyz")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isNotEmpty()
                .jsonPath("$.status").isEqualTo(400);
    }

    @Test
    void shouldHandleBoundaryValueMinEqualsMaxMinusOne() {
        webTestClient.get()
                .uri("/api/random?min=4&max=5")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.result").value(val -> {
                    int result = ((Number) val).intValue();
                    assert result == 4 || result == 5
                            : "Result " + result + " not in range [4, 5]";
                })
                .jsonPath("$.min").isEqualTo(4)
                .jsonPath("$.max").isEqualTo(5);
    }

    @Test
    void shouldHandleNegativeRange() {
        webTestClient.get()
                .uri("/api/random?min=-10&max=-5")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.result").value(val -> {
                    int result = ((Number) val).intValue();
                    assert result >= -10 && result <= -5
                            : "Result " + result + " not in range [-10, -5]";
                })
                .jsonPath("$.min").isEqualTo(-10)
                .jsonPath("$.max").isEqualTo(-5);
    }

    @Test
    void shouldHandleLargeRange() {
        webTestClient.get()
                .uri("/api/random?min=0&max=1000000")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.result").value(val -> {
                    int result = ((Number) val).intValue();
                    assert result >= 0 && result <= 1000000
                            : "Result " + result + " not in range [0, 1000000]";
                });
    }

    @Test
    void shouldExposeActuatorHealthEndpoint() {
        webTestClient.get()
                .uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    @Test
    void shouldIncrementRequestCounter() {
        // Make a request to increment the counter
        webTestClient.get()
                .uri("/api/random?min=1&max=10")
                .exchange()
                .expectStatus().isOk();

        // Verify the metric is available via actuator
        webTestClient.get()
                .uri("/actuator/metrics/random.requests.total")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("random.requests.total")
                .jsonPath("$.measurements[0].value").value(val -> {
                    double count = ((Number) val).doubleValue();
                    assert count >= 1.0 : "Counter should be at least 1, was " + count;
                });
    }
}
