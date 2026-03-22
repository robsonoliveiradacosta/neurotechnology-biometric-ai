package com.example.biometric.resource;

import com.example.biometric.dto.request.ImageRequest;
import com.example.biometric.service.FaceService;
import jakarta.inject.Inject;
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
    public Response enroll(ImageRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.enroll(request)).build();
    }

    @Path("/identify")
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response identify(ImageRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.identify(request)).build();
    }

    @Path("/detect-facial-features")
    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response detectFacialFeatures(ImageRequest request) {
        return Response.status(Response.Status.CREATED).entity(service.detectFacialFeatures(request)).build();
    }
}
