package com.example.biometric.dto.response;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EnrollResponseSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void serializes_allFields() throws Exception {
        String json = mapper.writeValueAsString(
                new EnrollResponse("uuid-1", "ok", List.of("bad1.jpg", "bad2.jpg")));
        assertTrue(json.contains("\"uuid\""));
        assertTrue(json.contains("\"uuid-1\""));
        assertTrue(json.contains("\"message\""));
        assertTrue(json.contains("\"ok\""));
        assertTrue(json.contains("\"rejectedImages\""));
        assertTrue(json.contains("\"bad1.jpg\""));
        assertTrue(json.contains("\"bad2.jpg\""));
    }

    @Test
    void serializes_withEmptyRejectedImages() throws Exception {
        String json = mapper.writeValueAsString(new EnrollResponse("uuid-1", "ok", List.of()));
        assertTrue(json.contains("\"rejectedImages\":[]"));
    }

    @Test
    void deserializes_fromJson() throws Exception {
        EnrollResponse response = mapper.readValue(
                "{\"uuid\":\"uuid-1\",\"message\":\"ok\",\"rejectedImages\":[\"bad.jpg\"]}",
                EnrollResponse.class);
        assertEquals("uuid-1", response.uuid());
        assertEquals("ok", response.message());
        assertEquals(List.of("bad.jpg"), response.rejectedImages());
    }

    @Test
    void deserializes_withNullUuid() throws Exception {
        EnrollResponse response = mapper.readValue(
                "{\"message\":\"ok\",\"rejectedImages\":[]}", EnrollResponse.class);
        assertNull(response.uuid());
        assertEquals("ok", response.message());
        assertTrue(response.rejectedImages().isEmpty());
    }
}
