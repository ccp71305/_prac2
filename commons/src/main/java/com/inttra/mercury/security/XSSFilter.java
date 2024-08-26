package com.inttra.mercury.security;

import com.google.common.base.Strings;
import com.google.inject.Singleton;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import lombok.extern.slf4j.Slf4j;


import jakarta.annotation.Priority;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.MultivaluedMap;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Singleton
@PreMatching
@Priority(91)
@Slf4j
public class XSSFilter implements ContainerRequestFilter {

    // The  below list of headers  and  excluded  from the  XSS validations
    private final List<String> EXCLUDED_HEADERS = Arrays.asList("Cookie", "User-Agent")
            .stream().map(String::toLowerCase).collect(Collectors.toList());

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {

        // find XSS values in Header Values
        if(hasXSSValues(requestContext.getHeaders())) {
            throw new WebApplicationException("XSS Values found in Headers. Please check the request", Response.Status.BAD_REQUEST);
        }

        // find XSS values in Query Parameters Values
        if(hasXSSValues(requestContext.getUriInfo().getQueryParameters())) {
            throw new WebApplicationException("XSS Values found in Query Parameters. Please check the request", Response.Status.BAD_REQUEST);
        }

        //TODO: Cookie Validation TBD

    }


    private boolean hasXSSValues(MultivaluedMap<String, String> parameters) {
        if (parameters != null && !parameters.isEmpty()) {
            return parameters.entrySet().stream()
                    .filter(Objects::nonNull)
                    .filter(entry -> !EXCLUDED_HEADERS.contains(Strings.nullToEmpty(entry.getKey()).toLowerCase()))
                    .map(Map.Entry::getValue)
                    .filter(Objects::nonNull)
                    .flatMap(List::stream)
                    .filter(Objects::nonNull)
                    .anyMatch(paramValue -> XSSUtils.matchedXSSPattern(paramValue));
        }
        return false;
    }

}