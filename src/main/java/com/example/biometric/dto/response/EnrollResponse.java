package com.example.biometric.dto.response;

import java.util.List;

public record EnrollResponse(String uuid, String message, List<String> rejectedImages) {
}
