package com.example.biometric.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class IdentifyResponseSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void serializes_idAndScoreFields() throws Exception {
        String json = mapper.writeValueAsString(new IdentifyResponse("subject-1", 48000));
        assertTrue(json.contains("\"id\""));
        assertTrue(json.contains("\"score\""));
    }

    @Test
    void score_isNumericNotString() throws Exception {
        JsonNode node = mapper.readTree(mapper.writeValueAsString(new IdentifyResponse("subject-1", 48000)));
        assertTrue(node.get("score").isNumber());
    }

    @Test
    void deserializes_fromJson() throws Exception {
        IdentifyResponse response = mapper.readValue("{\"id\":\"abc\",\"score\":48000}", IdentifyResponse.class);
        assertEquals("abc", response.id());
        assertEquals(48000, response.score());
    }
}
