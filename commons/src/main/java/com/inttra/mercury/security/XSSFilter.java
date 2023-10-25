package com.inttra.mercury.security;

import com.google.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.Priority;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.MultivaluedMap;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Singleton
@PreMatching
@Priority(91)
@Slf4j
public class XSSFilter implements ContainerRequestFilter {
    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {

        // find XSS values in Header Values
        if(hasXSSValues(requestContext.getHeaders())) {
            throw new IllegalArgumentException("XSS Values found in Headers. Please check the request");
        }

        // find XSS values in Query Parameters Values
        if(hasXSSValues(requestContext.getUriInfo().getQueryParameters())) {
            throw new IllegalArgumentException("XSS Values found in Query Parameters. Please check the request");
        }

        //TODO: Cookie Validation TBD

    }


    private boolean hasXSSValues(MultivaluedMap<String, String> parameters) {
        if(parameters != null && !parameters.isEmpty()) {
            return parameters.entrySet().stream()
                    .map(Map.Entry::getValue)
                    .filter(Objects::nonNull)
                    .flatMap(List::stream)
                    .filter(Objects::nonNull)
                    .anyMatch(paramValue -> XSSUtils.matchedXSSPattern(paramValue));
        }
        return false;
    }

}
