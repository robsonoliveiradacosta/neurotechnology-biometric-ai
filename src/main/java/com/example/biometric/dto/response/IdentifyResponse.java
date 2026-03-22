package com.example.biometric.dto.response;

import java.util.List;

public record IdentifyResponse(String id, int score, List<String> photos) {
}
