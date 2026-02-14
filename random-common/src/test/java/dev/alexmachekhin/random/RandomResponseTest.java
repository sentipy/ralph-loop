package dev.alexmachekhin.random;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class RandomResponseTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void fieldsAccessible() {
        var now = Instant.now();
        var response = new RandomResponse(42, 1, 100, now);
        assertEquals(42, response.result());
        assertEquals(1, response.min());
        assertEquals(100, response.max());
        assertEquals(now, response.timestamp());
    }

    @Test
    void serializeToJson() throws Exception {
        var response = new RandomResponse(42, 1, 100,
                Instant.parse("2025-01-01T00:00:00Z"));
        String json = mapper.writeValueAsString(response);
        assertTrue(json.contains("\"result\":42"));
        assertTrue(json.contains("\"min\":1"));
        assertTrue(json.contains("\"max\":100"));
        assertTrue(json.contains("2025-01-01"));
    }

    @Test
    void deserializeFromJson() throws Exception {
        String json = """
                {"result":42,"min":1,"max":100,"timestamp":"2025-01-01T00:00:00Z"}""";
        var response = mapper.readValue(json, RandomResponse.class);
        assertEquals(42, response.result());
        assertEquals(1, response.min());
        assertEquals(100, response.max());
        assertEquals(Instant.parse("2025-01-01T00:00:00Z"), response.timestamp());
    }

    @Test
    void roundTrip() throws Exception {
        var original = new RandomResponse(7, 1, 10, Instant.now());
        String json = mapper.writeValueAsString(original);
        var deserialized = mapper.readValue(json, RandomResponse.class);
        assertEquals(original, deserialized);
    }
}
