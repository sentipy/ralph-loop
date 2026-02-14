package dev.alexmachekhin.random.client;

import dev.alexmachekhin.random.RandomResponse;
import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import mockwebserver3.RecordedRequest;
import mockwebserver3.junit5.internal.MockWebServerExtension;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RandomNumberClientTest {

    private MockWebServer server;
    private RandomNumberClient client;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        client = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .maxRetries(0)
                .timeout(Duration.ofSeconds(5))
                .build();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.close();
    }

    @Test
    void shouldParseSuccessfulResponse() {
        String json = """
                {"result":42,"min":1,"max":100,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body(json)
                .addHeader("Content-Type", "application/json")
                .build());

        RandomResponse response = client.getRandomNumber(1, 100).block();

        assertNotNull(response);
        assertEquals(42, response.result());
        assertEquals(1, response.min());
        assertEquals(100, response.max());
        assertEquals(Instant.parse("2025-01-01T00:00:00Z"), response.timestamp());
    }

    @Test
    void shouldSendCorrectRequestPath() throws Exception {
        String json = """
                {"result":5,"min":1,"max":10,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body(json)
                .addHeader("Content-Type", "application/json")
                .build());

        client.getRandomNumber(1, 10).block();

        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals("/api/random?min=1&max=10", request.getRequestUrl().encodedPath()
                + "?" + request.getRequestUrl().encodedQuery());
    }

    @Test
    void shouldThrowInvalidRequestExceptionOn400() {
        String errorJson = """
                {"message":"min must be less than max","status":400,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(400)
                .body(errorJson)
                .addHeader("Content-Type", "application/json")
                .build());

        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> client.getRandomNumber(10, 5).block());
        assertEquals("min must be less than max", ex.getMessage());
        assertEquals(400, ex.getErrorResponse().status());
    }

    @Test
    void shouldThrowServiceUnavailableExceptionOn500() {
        server.enqueue(new MockResponse.Builder()
                .code(500)
                .body("Internal Server Error")
                .build());

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class,
                () -> client.getRandomNumber(1, 10).block());
        assertEquals(500, ex.getStatusCode());
    }

    @Test
    void shouldThrowServiceUnavailableExceptionOn503() {
        server.enqueue(new MockResponse.Builder()
                .code(503)
                .body("Service Unavailable")
                .build());

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class,
                () -> client.getRandomNumber(1, 10).block());
        assertEquals(503, ex.getStatusCode());
    }

    @Test
    void shouldTimeoutWhenServerIsSlow() {
        RandomNumberClient shortTimeoutClient = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .timeout(Duration.ofMillis(200))
                .maxRetries(0)
                .build();

        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body("{\"result\":1,\"min\":1,\"max\":10,\"timestamp\":\"2025-01-01T00:00:00Z\"}")
                .addHeader("Content-Type", "application/json")
                .headersDelay(2, TimeUnit.SECONDS)
                .build());

        assertThrows(RuntimeException.class,
                () -> shortTimeoutClient.getRandomNumber(1, 10).block());
    }

    @Test
    void shouldRetryOnServerError() throws Exception {
        RandomNumberClient retryClient = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .maxRetries(2)
                .minBackoff(Duration.ofMillis(50))
                .timeout(Duration.ofSeconds(10))
                .build();

        server.enqueue(new MockResponse.Builder()
                .code(500)
                .body("Internal Server Error")
                .build());
        server.enqueue(new MockResponse.Builder()
                .code(500)
                .body("Internal Server Error")
                .build());
        String json = """
                {"result":7,"min":1,"max":10,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body(json)
                .addHeader("Content-Type", "application/json")
                .build());

        RandomResponse response = retryClient.getRandomNumber(1, 10).block();

        assertNotNull(response);
        assertEquals(7, response.result());
        assertEquals(3, server.getRequestCount());
    }

    @Test
    void shouldExhaustRetriesOnPersistentServerError() {
        RandomNumberClient retryClient = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .maxRetries(2)
                .minBackoff(Duration.ofMillis(50))
                .timeout(Duration.ofSeconds(10))
                .build();

        for (int i = 0; i < 3; i++) {
            server.enqueue(new MockResponse.Builder()
                    .code(500)
                    .body("Internal Server Error")
                    .build());
        }

        assertThrows(RuntimeException.class,
                () -> retryClient.getRandomNumber(1, 10).block());
        assertEquals(3, server.getRequestCount());
    }

    @Test
    void shouldNotRetryOn400Error() {
        RandomNumberClient retryClient = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .maxRetries(2)
                .minBackoff(Duration.ofMillis(50))
                .timeout(Duration.ofSeconds(10))
                .build();

        String errorJson = """
                {"message":"bad request","status":400,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(400)
                .body(errorJson)
                .addHeader("Content-Type", "application/json")
                .build());

        assertThrows(InvalidRequestException.class,
                () -> retryClient.getRandomNumber(10, 5).block());
        assertEquals(1, server.getRequestCount());
    }

    @Test
    void shouldReturnResponseSynchronously() {
        String json = """
                {"result":42,"min":1,"max":100,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body(json)
                .addHeader("Content-Type", "application/json")
                .build());

        RandomResponse response = client.getRandomNumberSync(1, 100);

        assertNotNull(response);
        assertEquals(42, response.result());
        assertEquals(1, response.min());
        assertEquals(100, response.max());
    }

    @Test
    void shouldReturnResponseSynchronouslyWithServerDefaults() {
        String json = """
                {"result":55,"min":1,"max":100,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body(json)
                .addHeader("Content-Type", "application/json")
                .build());

        RandomResponse response = client.getRandomNumberSync();

        assertNotNull(response);
        assertEquals(55, response.result());
    }

    @Test
    void shouldSendRequestWithNoParamsForServerDefaults() throws Exception {
        String json = """
                {"result":55,"min":1,"max":100,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body(json)
                .addHeader("Content-Type", "application/json")
                .build());

        client.getRandomNumberSync();

        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals("/api/random", request.getRequestUrl().encodedPath());
        assertNull(request.getRequestUrl().encodedQuery());
    }

    @Test
    void shouldTimeoutSynchronousCallWhenServerIsSlow() {
        RandomNumberClient shortTimeoutClient = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .timeout(Duration.ofMillis(200))
                .maxRetries(0)
                .build();

        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body("{\"result\":1,\"min\":1,\"max\":10,\"timestamp\":\"2025-01-01T00:00:00Z\"}")
                .addHeader("Content-Type", "application/json")
                .headersDelay(2, TimeUnit.SECONDS)
                .build());

        assertThrows(RuntimeException.class,
                () -> shortTimeoutClient.getRandomNumberSync(1, 10));
    }

    @Test
    void shouldTimeoutSynchronousDefaultsCallWhenServerIsSlow() {
        RandomNumberClient shortTimeoutClient = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .timeout(Duration.ofMillis(200))
                .maxRetries(0)
                .build();

        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body("{\"result\":1,\"min\":1,\"max\":10,\"timestamp\":\"2025-01-01T00:00:00Z\"}")
                .addHeader("Content-Type", "application/json")
                .headersDelay(2, TimeUnit.SECONDS)
                .build());

        assertThrows(RuntimeException.class,
                () -> shortTimeoutClient.getRandomNumberSync());
    }

    @Test
    void shouldThrowInvalidRequestExceptionSynchronously() {
        String errorJson = """
                {"message":"min must be less than max","status":400,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(400)
                .body(errorJson)
                .addHeader("Content-Type", "application/json")
                .build());

        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> client.getRandomNumberSync(10, 5));
        assertEquals("min must be less than max", ex.getMessage());
    }

    @Test
    void shouldUseBuilderDefaults() {
        RandomNumberClient defaultClient = RandomNumberClient.builder()
                .baseUrl(server.url("/").toString())
                .build();

        String json = """
                {"result":50,"min":1,"max":100,"timestamp":"2025-01-01T00:00:00Z"}""";
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body(json)
                .addHeader("Content-Type", "application/json")
                .build());

        RandomResponse response = defaultClient.getRandomNumber(1, 100).block();
        assertNotNull(response);
        assertEquals(50, response.result());
    }
}
