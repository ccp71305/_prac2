package com.inttra.mercury.cloudsdk.notification.workflow;

/**
 * Represents an entity that is aware of workflow context within a workflow hierarchy.
 * This interface provides methods to access workflow identifiers at different levels of the hierarchy.
 * 
 */
public interface WorkflowAware {
    String getWorkflowId();
    String getParentWorkflowId();
    String getRootWorkflowId();
}
