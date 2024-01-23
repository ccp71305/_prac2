package com.inttra.mercury.database;

import lombok.Data;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

public class DatabaseUtilsTest {

    @Test
    public void paginate() {
        List<Integer> integerList = Arrays.asList(10, 12, 11);
        List<Integer> paginatedList = DatabaseUtils.paginate(integerList, 0, 2);
        Assert.assertNotNull(paginatedList);
        Assert.assertEquals(2, paginatedList.size());

        paginatedList = DatabaseUtils.paginate(integerList, 5, 2); // offset higher than size
        Assert.assertNotNull(paginatedList);
        Assert.assertEquals(0, paginatedList.size()); // empty result set

        paginatedList = DatabaseUtils.paginate(integerList, 0, 5); // offset + limit higher than size
        Assert.assertNotNull(paginatedList);
        Assert.assertEquals(3, paginatedList.size());

        paginatedList = DatabaseUtils.paginate(integerList, 2, 5); // offset + limit higher than size
        Assert.assertNotNull(paginatedList);
        Assert.assertEquals(1, paginatedList.size());

    }
}