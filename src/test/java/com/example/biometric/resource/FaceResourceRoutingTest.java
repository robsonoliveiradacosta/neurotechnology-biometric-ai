package com.example.biometric.resource;

import com.example.biometric.service.FaceService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;

@QuarkusTest
class FaceResourceRoutingTest {

    @InjectMock
    FaceService service;

    @Test
    void get_enrollPath_returns405() {
        given()
                .when().get("/v1/faces/enroll")
                .then()
                .statusCode(405);
    }

    @Test
    void get_identifyPath_returns405() {
        given()
                .when().get("/v1/faces/identify")
                .then()
                .statusCode(405);
    }

    @Test
    void post_unknownPath_returns404() {
        given()
                .when().post("/v1/faces/unknown")
                .then()
                .statusCode(404);
    }

    @Test
    void post_enrollWithJsonContentType_returns415() {
        given()
                .contentType("application/json")
                .body("{}")
                .when().post("/v1/faces/enroll")
                .then()
                .statusCode(415);
    }
}
