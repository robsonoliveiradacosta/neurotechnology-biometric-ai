package com.example.biometric.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.PartType;
import org.jboss.resteasy.reactive.multipart.FileUpload;

public record ImageRequest(
        @FormParam("image")
        @PartType(MediaType.APPLICATION_OCTET_STREAM)
        @NotNull(message = "Image is required")
        FileUpload image
) {

}
