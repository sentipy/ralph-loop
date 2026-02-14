# Random Number Generator Service

A multi-module Maven project that provides a reactive random number generator web service,
a Java client library for consuming it, and a shared module for common classes.

## Modules

- **random-common** — Shared DTOs (`RandomRequest`, `RandomResponse`, `ErrorResponse`) used by both server and client. Has no Spring dependencies.
- **random-server** — Spring Boot WebFlux REST service that generates random numbers via a reactive HTTP endpoint.
- **random-client** — Java client library using Spring WebClient with reactive and synchronous APIs, configurable timeout, and retry logic.

## Build

Requires Java 25 and Maven 3.9+.

```bash
mvn clean test
```

This compiles all modules, runs all tests, and fails the build on any test failure.

## Running the Server

```bash
cd random-server
mvn spring-boot:run
```

The server starts on port 8080 by default. Configuration in `random-server/src/main/resources/application.yml`:

| Property               | Default | Description                          |
|------------------------|---------|--------------------------------------|
| `server.port`          | 8080    | HTTP listen port                     |
| `app.random.default-min` | 1     | Default min when query param omitted |
| `app.random.default-max` | 100   | Default max when query param omitted |

## API

### `GET /api/random`

Generates a random integer between `min` and `max` (inclusive).

**Query Parameters**

| Parameter | Type | Required | Description                                 |
|-----------|------|----------|---------------------------------------------|
| `min`     | int  | No       | Lower bound (defaults to `app.random.default-min`) |
| `max`     | int  | No       | Upper bound (defaults to `app.random.default-max`) |

`min` must be less than `max`.

**Success Response** — `200 OK`

```json
{
  "result": 42,
  "min": 1,
  "max": 100,
  "timestamp": "2025-01-15T10:30:00Z"
}
```

**Error Response** — `400 Bad Request`

```json
{
  "message": "min must be less than max",
  "status": 400,
  "timestamp": "2025-01-15T10:30:00Z"
}
```

### Actuator Endpoints

- `GET /actuator/health` — Application health check.
- `GET /actuator/metrics/random.requests.total` — Total random number requests served.

## Using the Client Library

Add `random-client` (and `random-common`) as dependencies, then:

```java
import dev.alexmachekhin.random.client.RandomNumberClient;
import dev.alexmachekhin.random.RandomResponse;

// Build a client
RandomNumberClient client = RandomNumberClient.builder()
        .baseUrl("http://localhost:8080")
        .build();

// Reactive API
client.getRandomNumber(1, 100)
        .subscribe(response -> System.out.println("Got: " + response.result()));

// Synchronous API
RandomResponse response = client.getRandomNumberSync(1, 100);
System.out.println("Got: " + response.result());

// Use server defaults (no parameters)
RandomResponse defaults = client.getRandomNumberSync();
```

The builder supports optional configuration:

```java
RandomNumberClient client = RandomNumberClient.builder()
        .baseUrl("http://localhost:8080")
        .timeout(Duration.ofSeconds(10))
        .maxRetries(5)
        .minBackoff(Duration.ofMillis(200))
        .build();
```

HTTP errors are translated into typed exceptions:
- `InvalidRequestException` for 400 responses (carries the `ErrorResponse` body).
- `ServiceUnavailableException` for 5xx responses (retried with exponential backoff).
