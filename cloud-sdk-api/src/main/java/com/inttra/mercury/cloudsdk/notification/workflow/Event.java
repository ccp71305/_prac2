package com.inttra.mercury.cloudsdk.notification.workflow;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonPOJOBuilder;
import com.inttra.mercury.cloudsdk.notification.annotation.Annotations;
import com.inttra.mercury.cloudsdk.notification.util.DateConstants;
import com.inttra.mercury.cloudsdk.notification.util.JsonSupport;
import lombok.Data;
import lombok.Generated;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Represents an event in a workflow system with various attributes and metadata.
 * This class is immutable and uses the Builder pattern for object creation.
 * It includes information about workflow hierarchy, timestamps, and custom content.
 *
 * The class supports JSON serialization/deserialization and includes utility methods
 * for handling timestamp formatting.
 *
 * Key features:
 * - Workflow tracking (workflow ID, parent workflow ID, root workflow ID)
 * - Temporal information (timestamp, start timestamp, end timestamp)
 * - Event categorization (type, subtype, category, component)
 * - Custom content storage (messages, eventContent, tokens)
 * - JSON support (serialization/deserialization)
 *
 * @see WorkflowAware
 * @see JsonDeserialize
 * @see JsonInclude
 * @see JsonIgnoreProperties
 *
 */
@Data
@JsonDeserialize(builder = Event.Builder.class)
@JsonInclude(JsonInclude.Include.NON_EMPTY)
@JsonIgnoreProperties(ignoreUnknown = true)
public final class Event implements WorkflowAware {
    private final String eventId;
    private final String runId;
    private final String runTag;
    private final String category;
    private final String component;
    @JsonFormat(pattern = com.inttra.mercury.cloudsdk.notification.util.DateConstants.DEFAULT_DATE_TIME_PATTERN)
    private final LocalDateTime timestamp;
    private final String workflowId;
    private final String parentWorkflowId;
    private final String rootWorkflowId;
    @JsonFormat(pattern = DateConstants.DEFAULT_DATE_TIME_PATTERN)
    private final LocalDateTime startTimestamp;
    @JsonFormat(pattern = DateConstants.DEFAULT_DATE_TIME_PATTERN)
    private final LocalDateTime endTimestamp;
    private final String type;
    private final String subType;
    private final String status;
    private final Map<String, Object> messages;
    private final Map<String, Object> eventContent;
    private final Map<String, String> tokens;
    private Annotations annotations;
    
    private Event(Builder builder) {
        this.eventId = builder.eventId;
        this.runId = builder.runId;
        this.runTag = builder.runTag;
        this.category = builder.category;
        this.component = builder.component;
        this.timestamp = builder.timestamp;
        this.workflowId = builder.workflowId;
        this.parentWorkflowId = builder.parentWorkflowId;
        this.rootWorkflowId = builder.rootWorkflowId;
        this.startTimestamp = builder.startTimestamp;
        this.endTimestamp = builder.endTimestamp;
        this.type = builder.type;
        this.subType = builder.subType;
        this.status = builder.status;
        this.messages = builder.messages;
        this.eventContent = builder.eventContent;
        this.tokens = builder.tokens;
    }
    
    public static Event parseJson(String jsonString) {
        return JsonSupport.fromJson(jsonString, Event.class);
    }
    
    public String toJsonString() {
        return JsonSupport.toJsonString(this);
    }
    
    @JsonIgnore
    public String getTimestampAsString() {
        return DateConstants.DEFAULT_DATE_FORMATTER.format(getTimestamp());
    }
    
    @JsonIgnore
    public String getStartTimestampAsString() {
        return DateConstants.DEFAULT_DATE_FORMATTER.format(getStartTimestamp());
    }
    
    @JsonIgnore
    public String getEndTimestampAsString() {
        return com.inttra.mercury.cloudsdk.notification.util.DateConstants.DEFAULT_DATE_FORMATTER.format(getEndTimestamp());
    }
    
    @Generated
    public enum SubType {
        START_WORKFLOW("startWorkflow"),
        CLOSE_WORKFLOW("closeWorkflow");
        
        private String name;
        
        SubType(String name) {
            this.name = name;
        }
        
        public static SubType get(String name) {
            for (SubType subType : SubType.values()) {
                if (subType.name.equalsIgnoreCase(name)) {
                    return subType;
                }
            }
            return null;
        }
        
        public String getName() {
            return name;
        }
        
    }
    
    public static class Token {
        public static final String MFT_ID = "mftId";
        public static final String FILE_TYPE = "fileType";
        public static final String INBOUND_S3_FILE_NAME = "inboundS3FileName";
        public static final String XLOG_ID = "xlogId";
        public static final String ORIGINAL_FILE_NAME = "originalFileName";
        public static final String DROP_OFF_QUEUE = "dropOffQueue";
        public static final String PICK_UP_QUEUE = "pickupQueue";
        public static final String S3_DELIVERY_FILE_NAME_TOKEN = "s3DeliveryFileName";
        public static final String E2OPEN_TRANSACTION_ID = "E2openTransactionId";
    }
    
    public static class MessageToken {
        public static final String PICK_UP = "pickUpMessage";
    }
    
    @JsonPOJOBuilder(buildMethodName = "build", withPrefix = "set")
    public static class Builder {
        // Required parameters
        private String eventId;
        private LocalDateTime timestamp;
        private String workflowId;
        private String parentWorkflowId;
        private String rootWorkflowId;
        
        // Optional parameters
        private String runId;
        private String runTag;
        private String category;
        private String component;
        private LocalDateTime startTimestamp;
        private LocalDateTime endTimestamp;
        private String type;
        private String subType;
        private String status;
        private Map<String, Object> eventContent;
        private Map<String, Object> messages;
        private Map<String, String> tokens;
        
        protected Builder() {
        }
        
        public Builder(String workflowId, String parentWorkflowId, String rootWorkflowId, String eventId, LocalDateTime timestamp) {
            this.workflowId = workflowId;
            this.parentWorkflowId = parentWorkflowId;
            this.rootWorkflowId = rootWorkflowId;
            this.timestamp = timestamp;
            this.eventId = eventId;
        }
        
        public Builder(Event e) {
            this.eventId = e.getEventId();
            this.workflowId = e.getWorkflowId();
            this.parentWorkflowId = e.getParentWorkflowId();
            this.rootWorkflowId = e.getRootWorkflowId();
            this.runId = e.getRunId();
            this.runTag = e.getRunTag();
            this.category = e.getCategory();
            this.component = e.getComponent();
            this.startTimestamp = e.getStartTimestamp();
            this.endTimestamp = e.getEndTimestamp();
            this.type = e.getType();
            this.subType = e.getSubType();
            this.status = e.getStatus();
            this.messages = e.messages;
            this.eventContent = e.getEventContent();
            this.tokens = e.getTokens();
        }
        
        public Builder setEventId(String eventId) {
            this.eventId = eventId;
            return this;
        }
        
        public Builder setTimestamp(LocalDateTime timestamp) {
            this.timestamp = timestamp;
            return this;
        }
        
        public Builder setRunId(String val) {
            runId = val;
            return this;
        }
        
        public Builder setRunTag(String val) {
            runTag = val;
            return this;
        }
        
        public Builder setCategory(String val) {
            category = val;
            return this;
        }
        
        public Builder setComponent(String val) {
            component = val;
            return this;
        }
        
        public Builder setWorkflowId(String val) {
            workflowId = val;
            return this;
        }
        
        public Builder setParentWorkflowId(String val) {
            parentWorkflowId = val;
            return this;
        }
        
        public Builder setRootWorkflowId(String val) {
            rootWorkflowId = val;
            return this;
        }
        
        public Builder setType(String val) {
            type = val;
            return this;
        }
        
        public Builder setSubType(String val) {
            subType = val;
            return this;
        }
        
        public Builder setStatus(String val) {
            status = val;
            return this;
        }
        
        public Builder setStartTimestamp(LocalDateTime val) {
            startTimestamp = val;
            return this;
        }
        
        public Builder setEndTimestamp(LocalDateTime val) {
            endTimestamp = val;
            return this;
        }
        
        @JsonIgnore
        public Builder setEventContentFromJsonString(String val) {
            if (val != null) {
                eventContent = JsonSupport.fromJson(val, Map.class);
            }
            return this;
        }
        
        public Builder setPickupMessage(String value) {
            if (messages == null)
                messages = new HashMap();
            messages.put(MessageToken.PICK_UP, value);
            return this;
        }
        
        public Builder setMessages(Map<String, Object> val) {
            messages = val;
            return this;
        }
        
        public Builder setEventContent(Map<String, Object> val) {
            eventContent = val;
            return this;
        }
        
        public Builder setTokens(Map<String, String> val) {
            tokens = val;
            return this;
        }
        
        public Event build() {
            return new Event(this);
        }
    }
    
}
