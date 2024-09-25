package com.inttra.mercury.security;

import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.inttra.mercury.util.JsonSupport;
import lombok.extern.slf4j.Slf4j;

import jakarta.annotation.Priority;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.container.PreMatching;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.ext.ReaderInterceptor;
import jakarta.ws.rs.ext.ReaderInterceptorContext;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.Map;

@Provider
@PreMatching
@Priority(91)
@Slf4j
public class XSSInterceptor implements ReaderInterceptor {
    @Override
    public Object aroundReadFrom(ReaderInterceptorContext readerInterceptorContext) throws IOException, WebApplicationException {
        if (readerInterceptorContext.getHeaders() != null) {
            String contentType = readerInterceptorContext.getHeaders().getFirst("Content-Type");

            // Validate the input only for Json Payload messages
            if (MediaType.APPLICATION_JSON.equalsIgnoreCase(contentType)) {
                try (InputStream inputStream = readerInterceptorContext.getInputStream()) {
                    byte[] inputByteArr = inputStream.readAllBytes();
                    String requestBody = new String(inputByteArr, StandardCharsets.UTF_8);

                    //getting the request body after checking for HTML Tags and PATTERNS
                    String requestBodyAfterHTMLHandling = handlingHTMLTags(requestBody);
                    if ("[]".equals(requestBodyAfterHTMLHandling)) {
                        return readerInterceptorContext.proceed();
                    } else {
                        readerInterceptorContext.setInputStream(new ByteArrayInputStream(requestBodyAfterHTMLHandling.getBytes(StandardCharsets.UTF_8)));
                    }
                }catch (Exception e) {
                    throw new IllegalArgumentException("Error while parsing json : " + e.getMessage(), e);
                }
            }
        }
        return readerInterceptorContext.proceed();
    }

    private String handlingHTMLTags(String requestBody) {
        try {

            return handleJsonNode(JsonSupport.OBJECT_MAPPER.readTree(requestBody)).toString();

        }catch (JsonParseException jsonParseException){
            //Payload is not in Json format. Consider as String and clean XSS
            return XSSUtils.checkAndReplaceHTMLTagsAndPatterns(requestBody);
        }
        catch (Exception e) {
            throw new IllegalArgumentException("Error while parsing json : " + e.getMessage(), e);
        }

    }

    /*
    Passing the Json node for handling the Html tags
    As it is a recursive function
        1.Checks if it is an object - Calls back handleJsonNode.
        2.Checks if it is an Array - Calls back handleJsonNode.
        3.Finally, Check if Value contains Html Tag or Matches any Patterns.
            If True : Replace the Existing Html with Empty String ""  .
              HTML : <p>Sample</p> = >Sample</p>
              Patterns : "eval(.?)Name" = "Name".
     */
    private JsonNode handleJsonNode(JsonNode jsonNode) {
        if (jsonNode.isObject()) {
            ObjectNode objectNode = (ObjectNode) jsonNode;
            Iterator<Map.Entry<String, JsonNode>> iter = objectNode.fields();

            while (iter.hasNext()) {
                Map.Entry<String, JsonNode> entry = iter.next();
//              Checking if the entry is an Array
                if (entry.getValue().isArray()) {
                    entry.getValue().elements().forEachRemaining(listEntry -> {
                        if (listEntry.isObject()) {
                            handleJsonNode(listEntry);
                        }
                    });
                }
//              Checking the Entry is an object
                if (entry.getValue().isObject()) {
                    handleJsonNode(entry.getValue());
                }
//              Checkig of the String contains "<"  Or XssPattern
                if (entry.getValue().toString().contains("<") || XSSUtils.matchedXSSPattern(entry.getValue().toString())) {
                    if (entry.getValue().isArray()) {
                        ArrayNode clearedArray = JsonSupport.OBJECT_MAPPER.createArrayNode();
                        for (JsonNode value : entry.getValue()) {
                            String cleanedValue = XSSUtils.checkAndReplaceHTMLTagsAndPatterns(String.valueOf(value));
                            clearedArray.add(cleanedValue.replace("\"", ""));

                        }
                        ((ObjectNode) jsonNode).put(entry.getKey(), clearedArray);
                    } else {
                        String cleanedValue = XSSUtils.checkAndReplaceHTMLTagsAndPatterns(entry.getValue().asText());
                        ((ObjectNode) jsonNode).put(entry.getKey(), cleanedValue);
                    }
                }
            }
        } else if (jsonNode.isArray()) {
            if(jsonNode.isEmpty()) {
                return jsonNode;
            }else {
                for (JsonNode eachEntry : jsonNode){
                    handleJsonNode(eachEntry);
                }
            }
        } else if (jsonNode.isTextual()) {
            String cleanedValue = XSSUtils.checkAndReplaceHTMLTagsAndPatterns(jsonNode.toString());
            ObjectMapper mapper = JsonSupport.OBJECT_MAPPER;
            return mapper.valueToTree(cleanedValue);
        } else {
            throw new IllegalArgumentException("Error while parsing json : " + jsonNode);
        }
        return jsonNode;
    }

}