package com.inttra.mercury.networkservices.format.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Format model class representing a message format configuration from NetworkServices.
 *
 * This class encapsulates format information used for message processing in the
 * Mercury ecosystem, including format type, direction, versioning, and metadata.
 *
 * Usage Example:
 * <pre>
 * Format xmlFormat = Format.builder()
 *     .id(1)
 *     .code("XML_INBOUND")
 *     .format("XML")
 *     .directionCode("INBOUND")
 *     .active(true)
 *     .build();
 * </pre>
 *
 * @author Sandeep Gonthkar
 * @since 1.0
 * @see com.inttra.mercury.networkservices.format.FormatService
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Builder
public class Format {

    private int id;
    private String code;
    private String format;
    private String directionCode;
    private String envelopeCode;
    private String contextCode;
    private String description;
    private String envelopeVersion;
    private String inttraVersion;
    private boolean grouped;
    private boolean active;
    private Date createdDateUtc;
    private String createdBy;
    private Date lastModifiedDateUtc;
    private String lastModifiedBy;
}
