package com.example.biometric.resource;

import com.example.biometric.dto.request.EnrollRequest;
import com.example.biometric.dto.response.EnrollResponse;
import com.example.biometric.exception.BiometricOperationException;
import com.example.biometric.service.FaceService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@QuarkusTest
class FaceResourceEnrollTest {

    @InjectMock
    FaceService service;

    @Test
    void enroll_withSingleImage_returns201() {
        when(service.enroll(any(EnrollRequest.class)))
                .thenReturn(new EnrollResponse("abc-123", "Enrollment successful. Subject ID: abc-123. 1/1 image(s) accepted.", List.of()));

        given()
                .multiPart("images", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(201)
                .body("uuid", equalTo("abc-123"))
                .body("rejectedImages", empty());
    }

    @Test
    void enroll_withMultipleImages_callsServiceOnce() {
        when(service.enroll(any(EnrollRequest.class)))
                .thenReturn(new EnrollResponse("abc-123", "Enrollment successful. Subject ID: abc-123. 2/2 image(s) accepted.", List.of()));

        given()
                .multiPart("images", "face1.jpg", new byte[]{0x00}, "application/octet-stream")
                .multiPart("images", "face2.jpg", new byte[]{0x01}, "application/octet-stream")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(201);

        verify(service, times(1)).enroll(any(EnrollRequest.class));
    }

    @Test
    void enroll_responseIsJson() {
        when(service.enroll(any(EnrollRequest.class)))
                .thenReturn(new EnrollResponse("uuid-1", "ok", List.of()));

        given()
                .multiPart("images", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(201)
                .contentType(containsString("application/json"));
    }

    @Test
    void enroll_withNoImagePart_returns400() {
        given()
                .contentType("multipart/form-data")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(400);
    }

    @Test
    void enroll_withPartiallyValidImages_returns201WithRejectedNames() {
        when(service.enroll(any(EnrollRequest.class)))
                .thenReturn(new EnrollResponse("abc-123",
                        "Enrollment successful. Subject ID: abc-123. 1/3 image(s) accepted.",
                        List.of("face2.jpg", "face3.jpg")));

        given()
                .multiPart("images", "face1.jpg", new byte[]{0x00}, "application/octet-stream")
                .multiPart("images", "face2.jpg", new byte[]{0x01}, "application/octet-stream")
                .multiPart("images", "face3.jpg", new byte[]{0x02}, "application/octet-stream")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(201)
                .body("message", containsString("1/3 image(s) accepted."))
                .body("rejectedImages", hasItems("face2.jpg", "face3.jpg"));
    }

    @Test
    void enroll_whenNoValidFaceFound_returns422() {
        when(service.enroll(any(EnrollRequest.class)))
                .thenThrow(new BiometricOperationException("No usable faces found in any of the provided images."));

        given()
                .multiPart("images", "face1.jpg", new byte[]{0x00}, "application/octet-stream")
                .multiPart("images", "face2.jpg", new byte[]{0x01}, "application/octet-stream")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(422)
                .body("message", equalTo("No usable faces found in any of the provided images."));
    }

    @Test
    void enroll_whenBiometricOperationFails_returns422() {
        when(service.enroll(any(EnrollRequest.class)))
                .thenThrow(new BiometricOperationException("Enrollment was unsuccessful. Status: OBJECT_NOT_FOUND."));

        given()
                .multiPart("images", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(422)
                .body("message", equalTo("Enrollment was unsuccessful. Status: OBJECT_NOT_FOUND."));
    }

    @Test
    void enroll_whenServiceThrows_returns500() {
        when(service.enroll(any(EnrollRequest.class)))
                .thenThrow(new RuntimeException("cluster unreachable"));

        given()
                .multiPart("images", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(500);
    }
}
