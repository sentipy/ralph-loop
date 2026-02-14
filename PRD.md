# PRD: Random Number Generator Service

## Overview
Build a multi-module Maven project that provides a reactive random
number generator web service, a Java client library for consuming
it, and a shared module for common classes.

## Tech Stack
- Java 25
- Spring Boot 4.0.2 (WebFlux)
- Maven Wrapper 3.9 (multi-module)
- JUnit 5 + WebTestClient for testing
- Jackson 3

**Important:** Before adding any dependency to any pom.xml, search
Maven Central (https://search.maven.org) for the latest stable
release version of that dependency. Do not hardcode assumed
versions - always verify and use the most recent stable release
available at the time of implementation.

## Project Structure

    random-number-service/
    ├── pom.xml                          # Parent POM
    ├── random-common/                   # Shared DTOs and constants
    │   ├── pom.xml
    │   └── src/
    ├── random-server/                   # WebFlux REST service
    │   ├── pom.xml
    │   └── src/
    └── random-client/                   # Java client library
        ├── pom.xml
        └── src/

## User Stories

### 1. Parent POM and Module Structure
- [ ] Create the parent pom.xml with groupId dev.alexmachekhin,
  artifactId random-number-service, and packaging type pom.
  Declare three submodules: random-common, random-server,
  and random-client. Define Java 25 as the source and target
  version. Base Java package is dev.alexmachekhin.random.
  Use Spring Boot 4.0.2 BOM for dependency
  management. Pin maven-compiler-plugin to Java 25.
  Verify the project compiles with `mvn clean compile`.

### 2. Common Module - Request and Response Classes
- [ ] Create the random-common module with its own pom.xml
  referencing the parent. Define a RandomRequest record
  with fields min (int) and max (int) including validation
  (min must be less than max). Define a RandomResponse
  record with fields result (int), min (int), max (int),
  and timestamp (Instant). Define an ErrorResponse record
  with fields message (String), status (int), and
  timestamp (Instant). Add unit tests for validation logic
  and serialization/deserialization to JSON. All tests must
  pass before marking complete.

### 3. Server Module - WebFlux Random Number Endpoint
- [ ] Create the random-server module depending on random-common.
  Add Spring Boot WebFlux starter dependency. Implement a
  reactive GET endpoint at /api/random accepting query
  parameters min and max. The endpoint should generate a
  random integer between min and max (inclusive) and return
  a RandomResponse as JSON. Add input validation: both
  parameters are required, min must be less than max, both
  must be valid integers. Return 400 Bad Request with an
  ErrorResponse for invalid input. Add a global exception
  handler using @ControllerAdvice for consistent error
  responses. Write integration tests using WebTestClient
  covering: successful random generation, missing parameters,
  min greater than max, non-integer input, and boundary
  values (e.g. min equals max minus one). All tests must
  pass before marking complete.

### 4. Server Module - Configuration and Actuator
- [ ] Add application.yml with server port configuration
  (default 8080) and configurable default min/max values
  via custom properties (random.default-min=1,
  random.default-max=100). When min or max query parameters
  are omitted, fall back to these configured defaults
  instead of returning 400. Add Spring Boot Actuator with
  a health endpoint at /actuator/health. Add a custom
  actuator metric that counts total random number requests.
  Write tests verifying default value fallback behavior
  and actuator health endpoint availability.

### 5. Client Module - Reactive Java Client
- [ ] Create the random-client module depending on
  random-common. Implement a RandomNumberClient class using
  Spring WebClient that calls /api/random and returns
  Mono<RandomResponse>. The client should accept a base URL
  in its constructor. Provide a builder or factory method
  for easy instantiation: RandomNumberClient.builder()
  .baseUrl("http://localhost:8080").build(). Add
  configurable timeout (default 5 seconds) and retry logic
  (default 3 retries with exponential backoff). Translate
  HTTP error responses into typed exceptions:
  InvalidRequestException for 400, ServiceUnavailableException
  for 5xx. Write unit tests using MockWebServer to verify:
  successful response parsing, timeout behavior, retry on
  server error, and error response translation. All tests
  must pass before marking complete.

### 6. Client Module - Synchronous Wrapper
- [ ] Add a synchronous wrapper method
  getRandomNumberSync(int min, int max) that blocks and
  returns a RandomResponse directly, for consumers who
  don't use reactive types. The method should respect the
  configured timeout. Add an overloaded method with no
  parameters that uses server defaults. Write tests for
  both synchronous methods including timeout behavior.

### 7. Integration Test - End-to-End
- [ ] Create an integration test in random-client that starts
  the random-server using @SpringBootTest with a random
  port, then uses RandomNumberClient to make actual HTTP
  requests against it. Verify successful round-trip:
  client sends request, server generates random number,
  client deserializes response correctly. Verify the
  returned result falls within the requested min/max range
  across 100 requests. Verify error handling end-to-end
  by sending invalid parameters through the client and
  confirming the correct typed exception is thrown.

### 8. Documentation and Build Verification
- [ ] Add a README.md at the project root with: project
  overview, module descriptions, build instructions
  (mvn clean test), how to run the server, how to use
  the client library with a code example, and API
  documentation for the /api/random endpoint. Ensure
  `mvn clean test` from the project root compiles all
  modules, runs all tests, and produces artifacts
  successfully. Add maven-surefire-plugin configuration
  to fail the build on any test failure.

## Quality Gates
- All modules compile with zero errors and zero warnings
- All unit and integration tests pass
- `mvn clean test` succeeds from the project root
- No circular dependencies between modules
- random-common has no dependency on Spring framework