package com.inttra.mercury.cloudsdk.storage.config;

/**
 * Base interface for all cloud provider regions
 */
public interface RegionIdentifier {
    /**
     * Gets the region identifier as a string
     * @return String representation of the region
     */
    String getId();
    
    /**
     * Gets the display name of the region
     * @return Human-readable name of the region
     */
    String getDisplayName();
    
    String getRegionId();
    String getRegionName();
    boolean isGlobalRegion();
}
