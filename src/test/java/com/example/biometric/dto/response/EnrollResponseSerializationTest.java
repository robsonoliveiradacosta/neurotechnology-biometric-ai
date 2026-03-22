package com.example.biometric.dto.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnrollResponseSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void serializes_messageField() throws Exception {
        String json = mapper.writeValueAsString(new EnrollResponse("ok"));
        assertTrue(json.contains("\"message\""));
        assertTrue(json.contains("\"ok\""));
    }

    @Test
    void deserializes_fromJson() throws Exception {
        EnrollResponse response = mapper.readValue("{\"message\":\"ok\"}", EnrollResponse.class);
        assertEquals("ok", response.message());
    }
}
