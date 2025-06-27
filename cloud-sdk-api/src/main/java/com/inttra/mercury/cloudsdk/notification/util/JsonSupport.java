package com.inttra.mercury.cloudsdk.notification.util;

import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jdk8.Jdk8Module;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Utility class for JSON serialization and deserialization using Jackson.
 * <p>
 * Provides pre-configured {@link ObjectMapper} instances for general use and S3 archive-specific use.
 * Supports serialization, deserialization, deep copy, and pretty-printing of JSON.
 * </p>
 * <ul>
 *   <li>Handles Java 8 date/time types and optional types via registered modules.</li>
 *   <li>Customizes date/time deserialization to respect POJO {@code @JsonFormat} annotations.</li>
 *   <li>Provides methods to serialize/deserialize objects and arrays, with error handling.</li>
 *   <li>Supports deep copy of objects via JSON round-trip.</li>
 * </ul>
 * <p>
 * All methods are static and thread-safe.
 * </p>
 */
public final class JsonSupport {
    
    public static final ObjectMapper OBJECT_MAPPER;
    public static final ObjectMapper S3ARCHIVE_OBJECT_MAPPER;
    static {
        OBJECT_MAPPER = new ObjectMapper();
        configureObjectMapper(OBJECT_MAPPER);
    }
    static {
        S3ARCHIVE_OBJECT_MAPPER = new ObjectMapper();
        configureS3ArchiveObjectMapper(S3ARCHIVE_OBJECT_MAPPER);
    }
    
    public static final String EMPTY_OBJ = "{}";
    
    public static final void configureObjectMapper(ObjectMapper om) {
        JavaTimeModule javaTimeModule = new JavaTimeModule();
        // Default LocalDateTimeDeserializer does not respect @JsonFormat setting on the POJO, so registering the formatter is required here
        javaTimeModule.addDeserializer(LocalDateTime.class, new MultiFormatLocalDateTimeDeserializer());
        om.registerModule(new Jdk8Module());
        om.registerModule(javaTimeModule);
        om.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        om.configure(DeserializationFeature.ADJUST_DATES_TO_CONTEXT_TIME_ZONE, false);
        om.configure(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL, true);
        om.setSerializationInclusion(Include.NON_NULL);
        om.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }
    
    public static final void configureS3ArchiveObjectMapper(ObjectMapper om) {
        om.registerModule(new Jdk8Module())
            .registerModule(new JavaTimeModule())
            .configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false)
            .setSerializationInclusion(Include.NON_NULL)
            .setSerializationInclusion(Include.NON_DEFAULT)
            .setSerializationInclusion(Include.NON_EMPTY);
        om.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
    }
    
    public static final String toJson(Object o) {
        return toJson(OBJECT_MAPPER, o);
    }
    
    public static final String toS3Json(Object o) {
        return toJson(S3ARCHIVE_OBJECT_MAPPER, o);
    }
    
    public static final String toJson(ObjectMapper om, Object o) {
        try {
            return om.writeValueAsString(o);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
    
    public static <E> E fromJson(String s, Class<E> clazz) {
        return fromJson(OBJECT_MAPPER, s, clazz);
    }
    
    public static <E> E fromJson(ObjectMapper om, String s, Class<E> clazz) {
        try {
            return om.readValue(s, clazz);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    
    public static final <E> E deepCopy(E objectToCopy) {
        String serializedString = toJson(objectToCopy);
        return (E) fromJson(serializedString, objectToCopy.getClass());
    }
    
    public static <E> E fromJsonArrayString(String jsonString, TypeReference<E> type) {
        if (Objects.isNull(jsonString) || jsonString.isEmpty()) {
            throw new IllegalArgumentException("Empty JSON content not allowed");
        }
        try {
            return OBJECT_MAPPER.readValue(jsonString, type);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
    
    /**
     * Serialize a given object to JSON string
     */
    public static String toJsonString(Object object) {
        
        if (Objects.isNull(object)) {
            return EMPTY_OBJ;
        }
        
        try {
            return OBJECT_MAPPER.writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
    
    /**
     * Serialize a given object to JSON pretty print.
     * @param object
     * @return
     */
    public static String toJsonStringPretty(Object object) {
        
        if (Objects.isNull(object)) {
            return EMPTY_OBJ;
        }
        
        try {
            return OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(object);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }
    
    
    
}
