package com.inttra.mercury.dynamo.converter;

import org.junit.Before;
import org.junit.Test;

import java.time.Instant;
import java.util.Date;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class DateToEpochSecondTest {
    private DateToEpochSecond dateToEpochSecond;

    @Before
    public void setup() {
        dateToEpochSecond = new DateToEpochSecond();
    }

    @Test
    public void convertNull() {
        assertNull(dateToEpochSecond.convert(null));
    }

    @Test
    public void convertDate() {
        Instant now = Instant.now();
        Date date = Date.from(now);
        Long epochSeconds = date.getTime() / 1000;
        assertEquals(epochSeconds, dateToEpochSecond.convert(date));
    }

    @Test
    public void unconvertNull() {
        assertNull(dateToEpochSecond.unconvert(null));
    }

    @Test
    public void unconvertDate() {
        Instant now = Instant.now();
        Date date = Date.from(now);
        Long epochSeconds = date.getTime() / 1000;
        Date expectedDate = new Date(epochSeconds * 1000);
        assertEquals(expectedDate, dateToEpochSecond.unconvert(epochSeconds));
    }
}