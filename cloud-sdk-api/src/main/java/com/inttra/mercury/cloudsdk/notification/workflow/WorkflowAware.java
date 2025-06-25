package com.inttra.mercury.cloudsdk.notification.workflow;

public interface WorkflowAware {
    String getWorkflowId();
    String getParentWorkflowId();
    String getRootWorkflowId();
}
