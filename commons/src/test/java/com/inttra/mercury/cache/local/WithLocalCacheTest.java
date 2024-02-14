package com.inttra.mercury.cache.local;

import com.google.common.base.Ticker;
import com.google.inject.Guice;
import com.google.inject.Injector;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class WithLocalCacheTest {

    @WithLocalCache(cacheName = "cache1", expireAfterWriteInMinutes = 20)
    public Optional<Return1> fakeMethod1(Param1 param1, Param2 param2) {
        return Optional.of(new Return1());
    }

    @WithLocalCache(cacheName = "cache2", maximumSize = 2)
    public List<Return2> fakeMethod2(Param1 param1, Param2 param2) {
        return List.of(new Return2(), new Return2());
    }

    @WithLocalCache(cacheName = "cache3")
    public List<Return1> fakeMethod3(Param1 param1, Param2 param2) {
        throw new MockException("Mock exception message");
    }

    @WithLocalCache(cacheName = "cache4")
    public Return1 fakeMethod4() {
        return new Return1();
    }

    @WithLocalCache(cacheName = "cache5")
    public Return1 fakeMethod5() {
        return null;
    }

    int calledTimes = 0;
    @WithLocalCache(cacheName = "cache6")
    public Return1 fakeMethod6(Param1 param1) {
        calledTimes++;
        return null;
    }

    class Return1 {}
    class Return2 {}
    class Param1 {}
    class Param2 {}
    class MockException extends RuntimeException {
        public MockException(String message) {
            super(message);
        }
    }

    class FakeTicker extends Ticker {
        private final AtomicLong nanos = new AtomicLong();

        public FakeTicker advance(long time, TimeUnit timeUnit) {
            nanos.addAndGet(timeUnit.toNanos(time));
            return this;
        }

        @Override
        public long read() {
            return nanos.getAndAdd(0);
        }
    }


    private WithLocalCacheTest test;
    private LocalCacheProvider localCacheProvider;

    @Before
    public void before() {
        Injector injector = Guice.createInjector(new LocalCacheModule());
        test = injector.getInstance(WithLocalCacheTest.class);
        localCacheProvider = injector.getInstance(LocalCacheProvider.class);
    }

    @Test
    public void testSameObjectReturnedWhenSameMethodParams() {
        // params with null objects
        Optional<Return1> r1 = test.fakeMethod1(null, null);
        Optional<Return1> r2 = test.fakeMethod1(null, null);
        Assert.assertSame(r1.get(), r2.get());
        Assert.assertEquals(localCacheProvider.getNumberOfRecordInCache("cache1"), 1);

        // params with non null objects
        Param1 param1 = new Param1();
        Optional<Return1> r3 = test.fakeMethod1(param1, null);
        Optional<Return1> r4 = test.fakeMethod1(param1, null);
        Assert.assertSame(r3.get(), r4.get());
        Assert.assertEquals(localCacheProvider.getNumberOfRecordInCache("cache1"), 2);

        // params with non null objects
        Param2 param2 = new Param2();
        Optional<Return1> r5 = test.fakeMethod1(param1, param2);
        Optional<Return1> r6 = test.fakeMethod1(param1, param2);
        Assert.assertSame(r5.get(), r6.get());
        Assert.assertEquals(localCacheProvider.getNumberOfRecordInCache("cache1"), 3);
    }

    @Test
    public void testDifferentResultReturnedWhenDifferentMethodParams() {
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 0);

        // call two times with different params should save two record
        Param1 param1 = new Param1();
        Param2 param2 = new Param2();
        Optional<Return1> r1 = test.fakeMethod1(null, param2);
        Optional<Return1> r2 = test.fakeMethod1(param1, null);
        Assert.assertNotEquals(r1.get(), r2.get());
        Assert.assertEquals(localCacheProvider.getNumberOfRecordInCache("cache1"), 2);
    }

    @Test
    public void testReturnTypeAsExpected() {
        Param1 param1 = new Param1();
        Param2 param2 = new Param2();
        Optional<Return1> r2= test.fakeMethod1(param1, param2);
        Assert.assertSame(r2.get().getClass(), Return1.class);

        List<Return2> r1= test.fakeMethod2(param1, null);
        Assert.assertEquals(r1.size(), 2);
        Assert.assertSame(r1.get(0).getClass(), Return2.class);
    }

    @Test
    public void testNumberOfCacheCreated() {
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 0);

        // method 1 created the first cache
        test.fakeMethod1(null, null);
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 1);

        // method 2 created the second cache
        test.fakeMethod2(null, null);
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 2);

        // call method 1 again does not create more cache type
        test.fakeMethod1(null, null);
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 2);

    }

    @Test
    public void testCallMethodWithException() {
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 0);

        boolean exceptionHappens = false;
        try {
            test.fakeMethod3(null, null);
        } catch (Exception e) {
            exceptionHappens = true;
            Assert.assertEquals(e.getMessage(), "java.lang.RuntimeException: com.inttra.mercury.cache.local.WithLocalCacheTest$MockException: Mock exception message");
        }
        Assert.assertTrue(exceptionHappens);
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 1);
        Assert.assertEquals(localCacheProvider.getNumberOfRecordInCache("cache3"), 0);
    }

    @Test
    public void testWithNoParam() {
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 0);

        Return1 r1 = test.fakeMethod4();
        Return1 r2 = test.fakeMethod4();
        Assert.assertSame(r1.getClass(), Return1.class);
        Assert.assertSame(r1, r2);
    }

    @Test
    public void testReturnNull() {
        Assert.assertEquals(localCacheProvider.getNumberOfCaches(), 0);

        Return1 r1 = test.fakeMethod5();
        Assert.assertSame(r1, null);
        Assert.assertEquals(localCacheProvider.getNumberOfRecordInCache("cache5"), 1);
    }

    @Test
    public void testCacheHitOrMiss() {

        // method not called when cache hit
        Param1 param1 = new Param1();
        test.fakeMethod6(param1);
        Assert.assertEquals(1, test.calledTimes);
        test.fakeMethod6(param1);
        Assert.assertEquals(1, test.calledTimes);

        // method called when cache miss
        test.fakeMethod6(null);
        Assert.assertEquals(2, test.calledTimes);
    }

    @Test
    public void testCacheExpiry() {
        FakeTicker fakeTicker = new FakeTicker();
        localCacheProvider.ticker = fakeTicker;


        Param1 param1 = new Param1();
        Param2 param2 = new Param2();
        test.fakeMethod1(param1, param2);
        Assert.assertEquals(1, localCacheProvider.getNumberOfRecordInCache("cache1"));

        // check after 10 min
        fakeTicker.advance(10, TimeUnit.MINUTES);
        MethodInvocationKeyWrapper keyWrapper = new MethodInvocationKeyWrapper(List.of(param1, param2));
        Assert.assertNotNull(localCacheProvider.getIfPresent("cache1", keyWrapper));
        Assert.assertEquals(1, localCacheProvider.getNumberOfRecordInCache("cache1"));

        // check after 21 min
        fakeTicker.advance(11, TimeUnit.MINUTES);
        Assert.assertNull(localCacheProvider.getIfPresent("cache1", keyWrapper));
        Assert.assertEquals(0, localCacheProvider.getNumberOfRecordInCache("cache1"));
    }

    @Test
    public void testCacheSizeLimit() {
        Param1 param1 = new Param1();
        Param2 param2 = new Param2();
        MethodInvocationKeyWrapper key1 = new MethodInvocationKeyWrapper(List.of(param1, param2));
        MethodInvocationKeyWrapper key2 = new MethodInvocationKeyWrapper(Arrays.asList(null, param2));
        MethodInvocationKeyWrapper key3 = new MethodInvocationKeyWrapper(Arrays.asList(param1, null));

        // first record
        List<Return2> result1 = test.fakeMethod2(param1, param2);
        Assert.assertEquals(1, localCacheProvider.getNumberOfRecordInCache("cache2"));

        // second record
        List<Return2> result2 = test.fakeMethod2(null, param2);
        Assert.assertEquals(2, localCacheProvider.getNumberOfRecordInCache("cache2"));
        Assert.assertSame(result1, localCacheProvider.getIfPresent("cache2", key1));
        Assert.assertSame(result2, localCacheProvider.getIfPresent("cache2", key2));

        // third record but size still 2, result1 got kicked out from cache
        List<Return2> result3 = test.fakeMethod2(param1, null);
        Assert.assertEquals(2, localCacheProvider.getNumberOfRecordInCache("cache2"));
        Assert.assertSame(result2, localCacheProvider.getIfPresent("cache2", key2));
        Assert.assertSame(result3, localCacheProvider.getIfPresent("cache2", key3));
        Assert.assertNull(localCacheProvider.getIfPresent("cache2", key1));

    }
}
