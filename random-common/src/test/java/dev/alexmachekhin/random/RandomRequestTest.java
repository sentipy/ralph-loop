package dev.alexmachekhin.random;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class RandomRequestTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void validRequest() {
        var request = new RandomRequest(1, 10);
        assertEquals(1, request.min());
        assertEquals(10, request.max());
    }

    @Test
    void minEqualToMaxThrows() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new RandomRequest(5, 5));
        assertEquals("min must be less than max", ex.getMessage());
    }

    @Test
    void minGreaterThanMaxThrows() {
        var ex = assertThrows(IllegalArgumentException.class,
                () -> new RandomRequest(10, 1));
        assertEquals("min must be less than max", ex.getMessage());
    }

    @Test
    void negativeValuesValid() {
        var request = new RandomRequest(-10, -1);
        assertEquals(-10, request.min());
        assertEquals(-1, request.max());
    }

    @Test
    void serializeToJson() throws Exception {
        var request = new RandomRequest(1, 100);
        String json = mapper.writeValueAsString(request);
        assertTrue(json.contains("\"min\":1"));
        assertTrue(json.contains("\"max\":100"));
    }

    @Test
    void deserializeFromJson() throws Exception {
        String json = """
                {"min":1,"max":100}""";
        var request = mapper.readValue(json, RandomRequest.class);
        assertEquals(1, request.min());
        assertEquals(100, request.max());
    }

    @Test
    void deserializeInvalidThrows() {
        String json = """
                {"min":10,"max":5}""";
        assertThrows(Exception.class,
                () -> mapper.readValue(json, RandomRequest.class));
    }

    @Test
    void roundTrip() throws Exception {
        var original = new RandomRequest(42, 99);
        String json = mapper.writeValueAsString(original);
        var deserialized = mapper.readValue(json, RandomRequest.class);
        assertEquals(original, deserialized);
    }
}
