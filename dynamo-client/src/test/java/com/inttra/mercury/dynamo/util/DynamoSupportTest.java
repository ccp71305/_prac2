package com.inttra.mercury.dynamo.util;

import com.google.common.base.Strings;
import lombok.extern.slf4j.Slf4j;
import org.junit.Before;
import org.junit.Test;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;

@Slf4j
public class DynamoSupportTest {
    private int limit = 1024 * 300 + 1;

    DynamoSupport dynamoSupport;

    @Before
    public void setup() {
        dynamoSupport = new DynamoSupport();
    }

    @Test
    public void objectToStringNullInput() {
        assertNull(dynamoSupport.objectToString(null));
    }

    @Test
    public void objectToStringSuccess() throws IOException {
        String input = Strings.repeat("a", limit);
        String dyanamoString = dynamoSupport.objectToString(input);
        log.info(dyanamoString);
    }

    @Test
    public void objectToStringSmallInput() throws IOException {
        List<String> input = new ArrayList<>();
        input.add("a");
        input.add("b");
        String expectedResult = "java.util.ArrayList:[\"a\",\"b\"]";
        String actualResult = dynamoSupport.objectToString(input);
        assertEquals(expectedResult, actualResult);
    }

    @Test
    public void objectToStringLargeInput() throws IOException {
        byte[] compressResult = {31, -117, 8, 0, 0, 0, 0, 0, 0, 0, 43, -51, 75, -50, -49, 45, 40, 74, 45, 46, 78, 77, 81, 40, -50, 47, 45, 74, 78, 85, 72, 73, 44, 73, 4, 0, 10, 11, -48, 123, 24, 0, 0, 0};
        List<String> input = new ArrayList<>();
        String sample = "a";
        for (int i = 0; i < limit; i++) {
            input.add(sample);
        }
        String objectAsJsonStringLength = String.valueOf(limit * (sample.length() + 3) + 1);
        String actualResult = dynamoSupport.objectToString(input);
        assertEquals(objectAsJsonStringLength, actualResult.split("\\|",2)[0]);
    }

    @Test
    public void stringToObjectNullInput() {
        assertNull(dynamoSupport.stringToObject(null));
    }

    @Test
    public void stringToObjectInvalidSmallInput() {
        try {
            dynamoSupport.stringToObject("bad");
            fail("Exception should be thrown");
        } catch (DynamoSupportException e) {
            assertEquals("Input string could not be split into two element array. Found 1 for input bad", e.getMessage());
        }
    }

    @Test
    public void stringToObjectInvalidLargeInputMissingPipe() {
        try {
            dynamoSupport.stringToObject("1bad");
            fail("Exception should be thrown");
        } catch (DynamoSupportException e) {
            assertEquals("Expected 2 elements with compressed input but found 1, for input 1bad", e.getMessage());
        }
    }

    @Test
    public void stringToObjectInvalidLargeInputMissingColon() {
        try {
            dynamoSupport.stringToObject("1|bad");
            fail("Exception should be thrown");
        } catch (DynamoSupportException e) {
            assertEquals("Input string could not be split into two element array. Found 1 for input 1|bad", e.getMessage());;
        }
    }

    @Test
    public void stringToObjectInvalidLargeInputDecodeFailure() {
        try {
            dynamoSupport.stringToObject("1|bad:");
            fail("Exception should be thrown");
        } catch (DynamoSupportException e) {
            assertEquals("Input is not Base64 encoded. Could not decode", e.getMessage());
        }
    }

    @Test
    public void stringToObjectInvalidClassTypeFailure() throws IOException {
        try {
            dynamoSupport.stringToObject("36000001|:H4sIAAAAAAAAACvNS87PLShKLS5OTVEozi8tSk5VSEksSQQACgvQexgAAAA=");
            fail("Exception should be thrown");
        } catch (DynamoSupportException e) {
            assertEquals("Could not find Class type for given input value ''", e.getMessage());
        }
    }

    @Test(expected = DynamoSupportException.class)
    public void stringToObjectCastFailure() throws IOException {
        String result = dynamoSupport.stringToObject("36000001|java.util.ArrayList:H4sIAAAAAAAAACvNS87PLShKLS5OTVEozi8tSk5VSEksSQQACgvQexgAAAA=");
        log.info(result);
    }
}