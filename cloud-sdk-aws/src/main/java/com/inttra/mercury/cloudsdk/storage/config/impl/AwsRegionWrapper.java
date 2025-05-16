package com.inttra.mercury.cloudsdk.storage.config.impl;

import com.inttra.mercury.cloudsdk.storage.config.RegionIdentifier;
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
        
        // AWS SDK's toString() returns a formatted region name like "US East (N. Virginia)"
        return regionDelegate.toString();
    }
    
    @Override
    public String getRegionId() {
        return regionDelegate.id();
    }
    
    @Override
    public String getRegionName() {
        return regionDelegate.metadata().description();
    }
    
    @Override
    public boolean isGlobalRegion() {
        // AWS global services typically use us-east-1
        return regionDelegate.metadata().partition().name().equals("aws-global");
    }
    
}
