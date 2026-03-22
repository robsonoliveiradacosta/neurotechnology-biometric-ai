package com.example.biometric.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static com.example.biometric.dto.response.MatchLevel.*;

class IdentifyResponseSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void serializes_idScoreAndPhotosFields() throws Exception {
        String json = mapper.writeValueAsString(
                new IdentifyResponse("subject-1", 48000, STRONG, List.of("http://localhost:9000/faces/img.jpg")));
        assertTrue(json.contains("\"id\""));
        assertTrue(json.contains("\"score\""));
        assertTrue(json.contains("\"matchLevel\""));
        assertTrue(json.contains("\"photos\""));
    }

    @Test
    void score_isNumericNotString() throws Exception {
        JsonNode node = mapper.readTree(
                mapper.writeValueAsString(new IdentifyResponse("subject-1", 48000, STRONG, List.of())));
        assertTrue(node.get("score").isNumber());
    }

    @Test
    void deserializes_fromJson() throws Exception {
        IdentifyResponse response = mapper.readValue(
                "{\"id\":\"abc\",\"score\":48000,\"matchLevel\":\"STRONG\",\"photos\":[\"http://minio/faces/img.jpg\"]}",
                IdentifyResponse.class);
        assertEquals("abc", response.id());
        assertEquals(48000, response.score());
        assertEquals(STRONG, response.matchLevel());
        assertEquals(1, response.photos().size());
    }

    @Test
    void photos_isArray() throws Exception {
        JsonNode node = mapper.readTree(
                mapper.writeValueAsString(new IdentifyResponse("subject-1", 48000, STRONG,
                        List.of("http://a.com/1.jpg", "http://a.com/2.jpg"))));
        assertTrue(node.get("photos").isArray());
        assertEquals(2, node.get("photos").size());
    }
}
