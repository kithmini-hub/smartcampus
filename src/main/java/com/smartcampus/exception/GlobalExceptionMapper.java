package com.smartcampus.exception;

import com.smartcampus.model.ApiResponse;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.logging.Level;
import java.util.logging.Logger;

@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Throwable> {
    private static final Logger LOGGER = Logger.getLogger(GlobalExceptionMapper.class.getName());

    @Override
    public Response toResponse(Throwable exception) {
        // Let JAX-RS handle its own exceptions normally
        if (exception instanceof WebApplicationException) {
            return ((WebApplicationException) exception).getResponse();
        }
        LOGGER.log(Level.SEVERE, "Unexpected error occurred", exception);
        return Response.status(500)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiResponse(500, "Internal Server Error",
                        "An unexpected error occurred. Please contact the administrator."))
                .build();
    }
}