package com.smartcampus.exception;

import com.smartcampus.model.ApiResponse;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@Provider
public class RoomNotEmptyExceptionMapper implements ExceptionMapper<RoomNotEmptyException> {
    @Override
    public Response toResponse(RoomNotEmptyException exception) {
        return Response.status(409)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ApiResponse(409, "Conflict", exception.getMessage()))
                .build();
    }
}
