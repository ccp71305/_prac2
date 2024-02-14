package com.inttra.mercury.cache.local;

import com.google.inject.Inject;
import com.google.inject.Singleton;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;

@Singleton
@Slf4j
@NoArgsConstructor
@AllArgsConstructor
class LocalCacheInterceptor implements MethodInterceptor {

    @Inject
    LocalCacheProvider localCacheProvider;

    public Object invoke(MethodInvocation methodInvocation) {
        WithLocalCache annotation = methodInvocation.getMethod().getAnnotation(WithLocalCache.class);
        localCacheProvider.addNewCacheIfNotExists(annotation);

        String cacheName = annotation.cacheName();
        MethodInvocationKeyWrapper keyWrapper = new MethodInvocationKeyWrapper(methodInvocation);
        return localCacheProvider.getValue(cacheName, keyWrapper);
    }
}
