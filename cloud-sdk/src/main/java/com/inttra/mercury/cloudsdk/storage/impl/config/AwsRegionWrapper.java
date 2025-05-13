package com.inttra.mercury.cloudsdk.storage.impl.config;

import com.inttra.mercury.cloudsdk.storage.api.config.RegionIdentifier;
import lombok.Getter;
import software.amazon.awssdk.regions.Region;

import java.util.Objects;

/**
 * AWS implementation of RegionIdentifier
 */
@Getter
public class AwsRegionWrapper implements RegionIdentifier {
    private final Region regionDelegate;
    
    public AwsRegionWrapper(Region delegate) {
        this.regionDelegate = Objects.requireNonNull(delegate, "AWS region must not be null");
    }
    
    @Override
    public String getId() {
        return regionDelegate.id();
    }
    
    @Override
    public String getDisplayName() {
        return regionDelegate.toString();
    }
    
}
