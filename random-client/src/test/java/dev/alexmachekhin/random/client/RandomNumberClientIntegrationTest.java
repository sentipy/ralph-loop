package dev.alexmachekhin.random.client;

import dev.alexmachekhin.random.RandomResponse;
import dev.alexmachekhin.random.server.RandomServerApplication;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = RandomServerApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT
)
class RandomNumberClientIntegrationTest {

    @LocalServerPort
    private int port;

    private RandomNumberClient client;

    @BeforeEach
    void setUp() {
        client = RandomNumberClient.builder()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void shouldReturnValidResponseForSuccessfulRequest() {
        RandomResponse response = client.getRandomNumberSync(1, 100);

        assertNotNull(response);
        assertTrue(response.result() >= 1 && response.result() <= 100,
                "Result " + response.result() + " not in range [1, 100]");
        assertEquals(1, response.min());
        assertEquals(100, response.max());
        assertNotNull(response.timestamp());
    }

    @Test
    void shouldReturnResultWithinRangeAcross100Requests() {
        int min = 10;
        int max = 50;

        for (int i = 0; i < 100; i++) {
            RandomResponse response = client.getRandomNumberSync(min, max);
            assertNotNull(response);
            assertTrue(response.result() >= min && response.result() <= max,
                    "Request " + i + ": result " + response.result()
                            + " not in range [" + min + ", " + max + "]");
            assertEquals(min, response.min());
            assertEquals(max, response.max());
            assertNotNull(response.timestamp());
        }
    }

    @Test
    void shouldDeserializeResponseCorrectly() {
        RandomResponse response = client.getRandomNumber(5, 15).block();

        assertNotNull(response);
        assertEquals(5, response.min());
        assertEquals(15, response.max());
        assertTrue(response.result() >= 5 && response.result() <= 15);
        assertNotNull(response.timestamp());
    }

    @Test
    void shouldThrowInvalidRequestExceptionForMinGreaterThanMax() {
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> client.getRandomNumberSync(100, 1));

        assertEquals("min must be less than max", ex.getMessage());
        assertNotNull(ex.getErrorResponse());
        assertEquals(400, ex.getErrorResponse().status());
    }

    @Test
    void shouldThrowInvalidRequestExceptionForMinEqualsMax() {
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
                () -> client.getRandomNumberSync(5, 5));

        assertEquals("min must be less than max", ex.getMessage());
        assertNotNull(ex.getErrorResponse());
        assertEquals(400, ex.getErrorResponse().status());
    }

    @Test
    void shouldUseServerDefaultsWhenNoParamsProvided() {
        RandomResponse response = client.getRandomNumberSync();

        assertNotNull(response);
        assertEquals(1, response.min());
        assertEquals(100, response.max());
        assertTrue(response.result() >= 1 && response.result() <= 100,
                "Result " + response.result() + " not in range [1, 100]");
    }
}
