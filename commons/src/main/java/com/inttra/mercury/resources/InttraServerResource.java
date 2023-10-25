package com.inttra.mercury.resources;

import com.codahale.metrics.annotation.Timed;
import com.google.inject.Singleton;
import com.inttra.mercury.resources.util.AppVersion;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

/**
 * Resource for Admin Use
 */
@Singleton
@Path("/services")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class InttraServerResource {

    @GET
    @Timed
    @Path("/ping")
    public Response ping() {
        return Response.ok("{\"healthy\":\"true\"}", MediaType.APPLICATION_JSON).build();
    }

    @GET
    @Path("/version")
    public Response getAppVersion() {
        return Response.ok(new AppVersion(), MediaType.APPLICATION_JSON_TYPE).build();
    }
}
