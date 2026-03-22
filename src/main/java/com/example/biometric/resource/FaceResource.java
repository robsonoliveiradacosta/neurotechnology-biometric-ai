package com.example.biometric.resource;

import com.example.biometric.dto.request.EnrollRequest;
import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.service.FaceService;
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
        return Response.status(Response.Status.CREATED).entity(service.enroll(request)).build();
    }

    @Path("/identify")
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response identify(@Valid ImageRequest request) {
        return Response.ok(service.identify(request)).build();
    }
}
