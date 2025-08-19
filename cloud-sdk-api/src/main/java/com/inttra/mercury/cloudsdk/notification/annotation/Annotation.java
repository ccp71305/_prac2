package com.inttra.mercury.cloudsdk.notification.annotation;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;
import lombok.ToString;

/**
 * Represents an annotation with a specific type, code, and value.
 * <p>
 * This class is immutable and is intended to be used as a data transfer object
 * for notification annotations. It is JSON serializable/deserializable using Jackson.
 * </p>
 *
 * <p>
 * Example usage:
 * <pre>
 *     Annotation annotation = new Annotation("INFO", "CODE123", "Some value");
 * </pre>
 * </p>
 */
@EqualsAndHashCode
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public final class Annotation {
    
    private final String type;
    
    private final String code;
    
    private final String value;
    
    @JsonCreator
    public Annotation(@JsonProperty("type") String type,
                      @JsonProperty("code") String code,
                      @JsonProperty("value") String value) {
        this.type = type;
        this.code = code;
        this.value = value;
    }
    
    public String getType() {
        return type;
    }
    
    public String getCode() {
        return code;
    }
    
    public String getValue() {
        return value;
    }
    
}
