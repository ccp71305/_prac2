package com.inttra.mercury.module;

import com.google.inject.AbstractModule;
import com.inttra.mercury.config.ApplicationConfiguration;

/**
 *
 */
public class ApplicationConfigurationInjector<T extends ApplicationConfiguration> extends AbstractModule {

    T applicationConfiguration = null;
    Class<T> clazz = null;

    public ApplicationConfigurationInjector(T configuration, Class<T> clazz) {
        this.applicationConfiguration = configuration;
        this.clazz = clazz;
    }

    @Override
    protected void configure() {
        //Needed for Server (commons) components that need to work at the base class level.
        bind(ApplicationConfiguration.class).toInstance(applicationConfiguration);
        bind(clazz).toInstance(applicationConfiguration);
    }
}
