package com.example.biometric.dto.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnrollResponseSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void serializes_uuidAndMessageFields() throws Exception {
        String json = mapper.writeValueAsString(new EnrollResponse("uuid-1", "ok"));
        assertTrue(json.contains("\"uuid\""));
        assertTrue(json.contains("\"uuid-1\""));
        assertTrue(json.contains("\"message\""));
        assertTrue(json.contains("\"ok\""));
    }

    @Test
    void deserializes_fromJson() throws Exception {
        EnrollResponse response = mapper.readValue("{\"uuid\":\"uuid-1\",\"message\":\"ok\"}", EnrollResponse.class);
        assertEquals("uuid-1", response.uuid());
        assertEquals("ok", response.message());
    }

    @Test
    void deserializes_withNullUuid() throws Exception {
        EnrollResponse response = mapper.readValue("{\"message\":\"ok\"}", EnrollResponse.class);
        assertNull(response.uuid());
        assertEquals("ok", response.message());
    }
}
