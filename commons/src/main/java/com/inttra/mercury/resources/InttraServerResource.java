package com.inttra.mercury.resources;

import com.codahale.metrics.annotation.Timed;
import com.google.inject.Singleton;
import com.inttra.mercury.resources.util.AppVersion;

import com.inttra.mercury.util.ResourceHelper;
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
        try {
            AppVersion appVersion = ResourceHelper.getJsonResource("appversion.json",AppVersion.class);
            return Response.ok(appVersion, MediaType.APPLICATION_JSON_TYPE).build();
        }
        catch (Exception ex) {
            return Response.ok(AppVersion.builder().build(), MediaType.APPLICATION_JSON_TYPE).build();
        }
    }
}
