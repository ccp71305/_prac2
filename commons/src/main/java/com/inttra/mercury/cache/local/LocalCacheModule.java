package com.inttra.mercury.cache.local;

import com.google.inject.AbstractModule;
import com.google.inject.matcher.Matchers;
import io.dropwizard.core.setup.Environment;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.aopalliance.intercept.MethodInterceptor;

@AllArgsConstructor
@NoArgsConstructor
public class LocalCacheModule extends AbstractModule {

    private Environment environment;

    @Override
    protected void configure() {
        bind(LocalCacheProvider.class).toInstance(new LocalCacheProvider(environment));
        MethodInterceptor localCacheInterceptor = new LocalCacheInterceptor();
        bind(MethodInterceptor.class).toInstance(localCacheInterceptor);
        requestInjection(localCacheInterceptor);
        bindInterceptor(Matchers.any(), Matchers.annotatedWith(WithLocalCache.class), localCacheInterceptor);
    }
}
