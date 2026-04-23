package com.smartcampus.exception;

import com.smartcampus.model.ApiResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class SensorUnavailableExceptionMapper implements ExceptionMapper<SensorUnavailableException> {
    @Override
    public Response toResponse(SensorUnavailableException exception) {
        return Response.status(403)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiResponse(403, "Forbidden", exception.getMessage()))
                .build();
    }
}
