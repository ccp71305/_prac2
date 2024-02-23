package com.inttra.mercury.dynamo.util;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Spy;
import org.mockito.junit.MockitoJUnit;
import org.mockito.junit.MockitoRule;

import java.io.IOException;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;


public class GZipTest {
    @Spy
    GZip gZip;

    @Rule
    public MockitoRule mockitoRule = MockitoJUnit.rule();

    @Before
    public void setup() {
         gZip = new GZip();
    }

    @Test(expected = IllegalArgumentException.class)
    public void compressWithNullSourceArray() throws IOException {
        gZip.compress(null);
    }

    @Test
    public void compress() throws IOException {
        String sourceData = "uncompressed source data";
        byte[] expectedResult = {31, -117, 8, 0, 0, 0, 0, 0, 0, -1, 43, -51, 75, -50, -49, 45, 40, 74, 45, 46, 78, 77, 81, 40, -50, 47, 45, 74, 78, 85, 72, 73, 44, 73, 4, 0, 10, 11, -48, 123, 24, 0, 0, 0};
        byte[] actualResult = gZip.compress(sourceData.getBytes());
        assertEquals(Arrays.toString(expectedResult), Arrays.toString(actualResult));
    }

    @Test
    public void compressFailed() throws IOException {
        String sourceData = "uncompressed source data";
        byte[] expectedResult = {31, -117, 8, 0, 0, 0, 0, 0, 0, -1, 43, -51, 75, -50, -49, 45, 40, 74, 45, 46, 78, 77, 81, 40, -50, 47, 45, 74, 78, 85, 72, 73, 44, 73, 4, 0, 10, 11, -48, 123, 24, 0, 0, 0};
        byte[] actualResult = gZip.compress(sourceData.getBytes());
        assertEquals(Arrays.toString(expectedResult), Arrays.toString(actualResult));
    }

    @Test(expected = IllegalArgumentException.class)
    public void decompressWithNullSourceArray() throws IOException {
        gZip.decompress(null);
    }

    @Test
    public void decompress() throws IOException {
        String expectedResult = "uncompressed source data";
        byte[] compressedData = gZip.compress(expectedResult.getBytes());
        byte[] actualResult = gZip.decompress(compressedData);
        assertEquals(new String(actualResult), expectedResult);
    }
}