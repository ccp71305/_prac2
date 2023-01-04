package com.inttra.mercury.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.Scanner;

/**
 * Helper class for Resources
 */
public class ResourceHelper {
    public static String getResourceAsString(String resource) throws IOException {
        try (InputStream inputStream = ResourceHelper.class.getClassLoader().getResourceAsStream(resource);
             Scanner scanner = new Scanner(inputStream).useDelimiter("\\A")) {
            return scanner.hasNext() ? scanner.next() : "";
        }
    }

    public static final <E> E getJsonResource(String resource, Class<E> clazz) {
        try {
            return JsonSupport.OBJECT_MAPPER.readValue(getResource(resource), clazz);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static final InputStream getResource(String resource) {
        return ResourceHelper.class.getClassLoader().getResourceAsStream(resource);
    }

    public static  <T> T getJsonResource(String resource, TypeReference<T> type) throws IOException {
        return new ObjectMapper().readValue(getResourceAsString(resource), type);
    }
}
