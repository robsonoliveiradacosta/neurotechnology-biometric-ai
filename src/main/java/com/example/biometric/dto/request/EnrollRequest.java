package com.example.biometric.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.PartType;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import java.util.List;

public record EnrollRequest(
        @FormParam("images")
        @PartType(MediaType.APPLICATION_OCTET_STREAM)
        @NotEmpty(message = "At least one image is required")
        List<FileUpload> images
) {
}
