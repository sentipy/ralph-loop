package dev.alexmachekhin.random;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class ErrorResponseTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void fieldsAccessible() {
        var now = Instant.now();
        var error = new ErrorResponse("bad request", 400, now);
        assertEquals("bad request", error.message());
        assertEquals(400, error.status());
        assertEquals(now, error.timestamp());
    }

    @Test
    void serializeToJson() throws Exception {
        var error = new ErrorResponse("not found", 404,
                Instant.parse("2025-01-01T00:00:00Z"));
        String json = mapper.writeValueAsString(error);
        assertTrue(json.contains("\"message\":\"not found\""));
        assertTrue(json.contains("\"status\":404"));
        assertTrue(json.contains("2025-01-01"));
    }

    @Test
    void deserializeFromJson() throws Exception {
        String json = """
                {"message":"server error","status":500,"timestamp":"2025-06-01T12:00:00Z"}""";
        var error = mapper.readValue(json, ErrorResponse.class);
        assertEquals("server error", error.message());
        assertEquals(500, error.status());
        assertEquals(Instant.parse("2025-06-01T12:00:00Z"), error.timestamp());
    }

    @Test
    void roundTrip() throws Exception {
        var original = new ErrorResponse("timeout", 408, Instant.now());
        String json = mapper.writeValueAsString(original);
        var deserialized = mapper.readValue(json, ErrorResponse.class);
        assertEquals(original, deserialized);
    }
}
