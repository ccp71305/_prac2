package com.inttra.mercury.cloudsdk.notification.workflow;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import com.inttra.mercury.cloudsdk.notification.util.DateConstants;
import com.inttra.mercury.cloudsdk.notification.util.JsonSupport;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Represents metadata information for workflow processing.
 * This class is immutable and implements the WorkflowAware interface.
 * It contains information about workflow processing such as message IDs, workflow IDs,
 * file information, and processing status.
 *
 * The class uses the Builder pattern for object creation and supports JSON serialization/deserialization.
 * All fields are made final to ensure immutability.
 *
 * Constants for exit status:
 * - EXIT_STATUS_SUCCESS: Indicates successful completion
 * - EXIT_STATUS_FAILURE: Indicates processing failure
 * - EXIT_STATUS_SCHEDULED_FOR_RETRY: Indicates the process is scheduled for retry
 *
 * @see WorkflowAware
 * @see JsonDeserialize
 * @see JsonInclude
 * @see JsonIgnoreProperties
 *
 * Example usage:
 * <pre>
 * MetaData metadata = new MetaData.Builder(workflowId, parentWorkflowId, rootWorkflowId, 
 *                                         bucket, fileName, component, timestamp)
 *                         .setExitStatus(MetaData.EXIT_STATUS_SUCCESS)
 *                         .build();
 * </pre>
 */
@JsonDeserialize(builder = MetaData.Builder.class)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@EqualsAndHashCode
@ToString
public final class MetaData implements WorkflowAware {
    
    public static final String EXIT_STATUS_SUCCESS = "success";
    public static final String EXIT_STATUS_FAILURE = "failure";
    public static final String EXIT_STATUS_SCHEDULED_FOR_RETRY = "scheduledForRetry";
    private final String messageId;
    private final String workflowId;
    private final String rootWorkflowId;
    private final String parentWorkflowId;
    private final String bucket;
    private final String fileName;
    private final String component;
    private final String exitStatus;
    @JsonFormat(pattern = DateConstants.DEFAULT_DATE_TIME_PATTERN)
    private final LocalDateTime timestamp;
    private Map<String, String> projections = new HashMap<>();
    
    private MetaData(Builder builder) {
        messageId = builder.messageId;
        workflowId = builder.workflowId;
        rootWorkflowId = builder.rootWorkflowId;
        parentWorkflowId = builder.parentWorkflowId;
        bucket = builder.bucket;
        fileName = builder.fileName;
        component = builder.component;
        exitStatus = builder.exitStatus;
        timestamp = builder.timestamp;
        projections = builder.projections;
    }
    
    public static MetaData parseJson(String jsonString) {
        return JsonSupport.fromJson(jsonString, MetaData.class);
    }
    
    public String toJsonString() {
        return JsonSupport.toJsonString(this);
    }
    
    @JsonIgnore
    public String getTimestampAsString() {
        return DateConstants.DEFAULT_DATE_FORMATTER.format(getTimestamp());
    }
    
    public static class Projection {
        public static final String MFT_ID = "mftId";
        public static final String DISPATCHER_RECEIVED_TIME = "dispatcherStartRunTime";
        public static final String S3_EVENT_CREATED_TIME = "s3EventCreationTime";
        public static final String PICKUP_FILENAME = "pickupFileName";
        public static final String FILE_TYPE = "fileType";
        public static final String XLOG_ID = "xlogId";
        public static final String INBOUND_S3_FILENAME = "inboundS3FileName";
        public static final String ORIGINAL_FILENAME = "originalFileName";
        public static final String EDIID = "ediId";
        public static final String SUBMITTER_ID = "submitterId";
        public static final String SUBMITTER_HEADER = "submitterHeader";
        public static final String INTEGRATION_PROFILE_ID = "integrationProfileId";
        public static final String INTEGRATION_PROFILE_FORMAT_ID = "integrationProfileFormatId";
        public static final String INTERCHANGE_CONTROL_REFERENCENUMBER = "interchangeControlReferenceNumber";
        public static final String DOCUMENT_CONTROL_NUMBER = "documentControlNumber";
        public static final String FORMAT_ID = "formatId";
        public static final String CONTEXT_CODE = "contextCode";
        public static final String FORMAT_CODE = "formatCode";
        public static final String CANONICAL_JSON = "canonicalJson";
        public static final String RECIPIENT_EMAIL_ID = "recipientEmailId";
        public static final String TARGET_ID = "targetId";
        public static final String TARGET_TYPE = "targetType";
        public static final String OUTBOUND_INTEGRATION_PROFILE_ID = "outboundIntegrationProfileId";
        public static final String OUTBOUND_INTEGRATION_PROFILE_FORMAT_ID = "outboundIntegrationProfileFormatId";
        public static final String OUTBOUND_FORMAT_ID = "outboundFormatId";
        public static final String OUTBOUND_EDI_ID = "outboundEdiId";
        public static final String UNSTREAMED_REQUESTED = "unstreamedRequested";
        public static final String INFTPFILEPICKUPTIME = "inftpfilepickuptime";
    }
    
    @JsonPOJOBuilder(buildMethodName = "build", withPrefix = "set")
    public final static class Builder {
        
        private String messageId;
        private String workflowId;
        private String parentWorkflowId;
        private String rootWorkflowId;
        private String bucket;
        private String fileName;
        private String component;
        private LocalDateTime timestamp;
        private String exitStatus;
        private Map<String, String> projections = new HashMap<>();

        protected Builder() {

        }
        
        public Builder(String workflowId, String parentWorkflowId,
                       String rootWorkflowId, String bucket,
                       String fileName, String component, LocalDateTime timestamp) {
            messageId = UUID.randomUUID().toString();
            
            this.workflowId = workflowId;
            this.parentWorkflowId = parentWorkflowId;
            this.rootWorkflowId = rootWorkflowId;
            this.bucket = bucket;
            this.fileName = fileName;
            this.component = component;
            this.timestamp = timestamp;
        }
        
        public Builder(MetaData metaData) {
            this.messageId = metaData.getMessageId();
            this.workflowId = metaData.getWorkflowId();
            this.parentWorkflowId = metaData.getParentWorkflowId();
            this.rootWorkflowId = metaData.getRootWorkflowId();
            this.bucket = metaData.getBucket();
            this.fileName = metaData.getFileName();
            this.component = metaData.getComponent();
            this.exitStatus = metaData.getExitStatus();
            this.timestamp = metaData.getTimestamp();
            this.projections = metaData.getProjections();
        }
        
        public Builder setMessageId(String messageId) {
            this.messageId = messageId;
            return this;
        }
        
        public Builder setWorkflowId(String workflowId) {
            this.workflowId = workflowId;
            return this;
        }
        
        public Builder setParentWorkflowId(String parentWorkflowId) {
            this.parentWorkflowId = parentWorkflowId;
            return this;
        }
        
        public Builder setRootWorkflowId(String rootWorkflowId) {
            this.rootWorkflowId = rootWorkflowId;
            return this;
        }
        
        public Builder setBucket(String bucket) {
            this.bucket = bucket;
            return this;
        }
        
        public Builder setFileName(String fileName) {
            this.fileName = fileName;
            return this;
        }
        
        public Builder setComponent(String component) {
            this.component = component;
            return this;
        }
        
        public Builder setTimestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }
        
        public Builder setExitStatus(String val) {
            this.exitStatus = val;
            return this;
        }
        
        public Builder setProjections(Map<String, String> map) {
            this.projections.putAll(map);
            return this;
        }
        
        public Builder addProjections(String key, String value) {
            this.projections.put(key, value);
            return this;
        }
        
        public MetaData build() {
            return new MetaData(this);
        }
    }
}
