package com.inttra.mercury.cloudsdk.notification.annotation;

import com.fasterxml.jackson.annotation.JsonProperty;

import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a collection of {@link Annotation} objects.
 *
 * Provides methods to add annotations either by passing an {@code Annotation}
 * instance
 * or by specifying the annotation's type, code, and value.
 *
 * This class is immutable in terms of its reference, but the internal list of
 * annotations
 * can be modified using the provided methods.
 *
 * The {@code @JsonProperty("Annotations")} annotation is used to specify the
 * JSON property name
 * when serializing or deserializing this class.
 *
 * Lombok's {@code @EqualsAndHashCode} and {@code @Getter} annotations are used
 * to automatically
 * generate {@code equals()}, {@code hashCode()}, and getter methods.
 */
@EqualsAndHashCode
public final class Annotations {
    
    @JsonProperty("Annotations")
    @Getter
    private List<Annotation> annotations = new ArrayList<>();
    
    public void addAnnotations(Annotation annotation) {
        annotations.add(annotation);
    }
    
    public void addAnnotations(String type, String code, String value) {
        annotations.add(new Annotation(type, code, value));
    }
}