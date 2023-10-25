package com.inttra.mercury.module;

import com.google.inject.AbstractModule;
import com.inttra.mercury.config.ApplicationConfiguration;
import com.inttra.mercury.filters.JerseyClientRequestLoggingFilter;
import io.dropwizard.client.JerseyClientBuilder;
import io.dropwizard.core.setup.Environment;

import jakarta.ws.rs.client.Client;

/**
 *
 */
public class JerseyClientModule extends AbstractModule {

    Environment environment;
    ApplicationConfiguration config;

    public JerseyClientModule(ApplicationConfiguration config, Environment env) {
        this.config = config;
        this.environment = env;
    }

    @Override
    protected void configure() {
        // Jersey client setup.
        Client client = new JerseyClientBuilder(environment).using(config.
                getJerseyClientConfiguration()).build(environment.getName());
        client.register(JerseyClientRequestLoggingFilter.class);
        bind(Client.class).toInstance(client);
    }
}
