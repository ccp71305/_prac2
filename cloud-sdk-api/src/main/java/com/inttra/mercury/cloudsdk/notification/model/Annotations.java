package com.inttra.mercury.cloudsdk.notification.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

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