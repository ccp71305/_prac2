package com.inttra.mercury.messaging.model;

public interface WorkflowAware {
    String getWorkflowId();
    String getParentWorkflowId();
    String getRootWorkflowId();
}

