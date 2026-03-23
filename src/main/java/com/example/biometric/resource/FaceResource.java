package com.example.biometric.resource;

import com.example.biometric.dto.request.EnrollRequest;
import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.dto.response.EnrollResponse;
import com.example.biometric.exception.BiometricOperationException;
import com.example.biometric.service.FaceService;

import java.util.List;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/v1/faces")
public class FaceResource {

    @Inject
    FaceService service;

    @Path("/enroll")
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response enroll(@Valid EnrollRequest request) {
        try {
            return Response.status(Response.Status.CREATED).entity(service.enroll(request)).build();
        } catch (BiometricOperationException e) {
            return Response.status(422)
                    .entity(new EnrollResponse(null, e.getMessage(), List.of()))
                    .build();
        }
    }

    @Path("/identify")
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response identify(@Valid ImageRequest request) {
        return Response.ok(service.identify(request)).build();
    }
}
