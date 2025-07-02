package com.inttra.mercury.cloudsdk.messaging.api;

/**
 * The listener interface for receiving Queue messages.
 */
/**
 * Interface representing a message listener that can be started and stopped.
 * This interface defines the basic lifecycle operations for a listener component.
 * Implementations of this interface should handle the necessary setup and cleanup
 * operations when starting up or shutting down the listener.
 */
public interface Listener {
    /**
     * Start the listener
     */
    void startup();
    
    /**
     * Shutdown the listener
     */
    void shutdown();
    
}
