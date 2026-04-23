package com.smartcampus.resource;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/discovery")
public class DiscoveryResource {

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response discover() {
        String json = "{"
            + "\"api\":\"Smart Campus Sensor & Room Management API\","
            + "\"version\":\"1.0\","
            + "\"contact\":\"admin@smartcampus.ac.uk\","
            + "\"description\":\"RESTful API for managing campus rooms and sensors.\","
            + "\"resources\":{"
            +   "\"rooms\":\"/api/v1/rooms\","
            +   "\"sensors\":\"/api/v1/sensors\""
            + "}"
            + "}";
        return Response.ok(json).build();
    }
}     