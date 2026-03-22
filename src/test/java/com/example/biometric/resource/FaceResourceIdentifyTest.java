package com.example.biometric.resource;

import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.dto.response.IdentifyResponse;
import com.example.biometric.dto.response.MatchLevel;
import com.example.biometric.service.FaceService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@QuarkusTest
class FaceResourceIdentifyTest {

    @InjectMock
    FaceService service;

    @Test
    void identify_withValidImage_returns200() {
        when(service.identify(any(ImageRequest.class)))
                .thenReturn(List.of(new IdentifyResponse("subject-1", 48000, MatchLevel.STRONG, List.of())));

        given()
                .multiPart("image", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/identify")
                .then()
                .statusCode(200);
    }

    @Test
    void identify_returnsCorrectJsonShape() {
        when(service.identify(any(ImageRequest.class)))
                .thenReturn(List.of(new IdentifyResponse("subject-1", 48000, MatchLevel.STRONG,
                        List.of("http://localhost:9000/faces/2026/03/22/img.jpg"))));

        given()
                .multiPart("image", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/identify")
                .then()
                .statusCode(200)
                .body("[0].id", equalTo("subject-1"))
                .body("[0].score", equalTo(48000))
                .body("[0].matchLevel", equalTo("STRONG"))
                .body("[0].photos", hasSize(1));
    }

    @Test
    void identify_withNoMatches_returns200WithEmptyArray() {
        when(service.identify(any(ImageRequest.class)))
                .thenReturn(Collections.emptyList());

        given()
                .multiPart("image", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/identify")
                .then()
                .statusCode(200)
                .body("", hasSize(0));
    }

    @Test
    void identify_withMultipleMatches_returnsAll() {
        when(service.identify(any(ImageRequest.class)))
                .thenReturn(List.of(
                        new IdentifyResponse("subject-1", 48000, MatchLevel.STRONG, List.of()),
                        new IdentifyResponse("subject-2", 35000, MatchLevel.GOOD, List.of()),
                        new IdentifyResponse("subject-3", 21000, MatchLevel.FAIR, List.of())
                ));

        given()
                .multiPart("image", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/identify")
                .then()
                .statusCode(200)
                .body("", hasSize(3));
    }

    @Test
    void identify_withNoImagePart_returns400() {
        given()
                .contentType("multipart/form-data")
                .when().post("/v1/faces/identify")
                .then()
                .statusCode(400);
    }

    @Test
    void identify_whenServiceThrows_returns500() {
        when(service.identify(any(ImageRequest.class)))
                .thenThrow(new RuntimeException("SDK error"));

        given()
                .multiPart("image", "face.jpg", new byte[]{0x00}, "application/octet-stream")
                .when().post("/v1/faces/identify")
                .then()
                .statusCode(500);
    }
}
