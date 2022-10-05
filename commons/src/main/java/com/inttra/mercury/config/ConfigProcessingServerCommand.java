package com.inttra.mercury.config;

import io.dropwizard.Application;
import io.dropwizard.Configuration;
import io.dropwizard.cli.ServerCommand;
import io.dropwizard.configuration.ConfigurationSourceProvider;
import io.dropwizard.setup.Bootstrap;
import net.sourceforge.argparse4j.inf.Namespace;

/**
 * Extends default ServerCommand to perform config transformation before actual parse.
 */
public class ConfigProcessingServerCommand<T extends Configuration> extends ServerCommand<T> {
    public ConfigProcessingServerCommand(Application<T> application) {
        super(application);
    }

    @Override
    public void run(Bootstrap<?> bootstrap, Namespace namespace) throws Exception {
        ConfigurationSourceProvider configProvider = bootstrap.getConfigurationSourceProvider();
        ConfigurationSourceProvider configTransformer = getConfigTransformer(configProvider);
        bootstrap.setConfigurationSourceProvider(configTransformer);
        super.run(bootstrap, namespace);
    }

    private ConfigurationSourceProvider getConfigTransformer(ConfigurationSourceProvider configProvider) {
        final ParameterStoreConfigTransform parameterStoreConfigTransform = new ParameterStoreConfigTransform(new ParameterStoreLookup());
        final TrimConfigCommentsTransform trimConfigCommentsTransform = new TrimConfigCommentsTransform();
        return new ChainingConfigTransformer(configProvider, trimConfigCommentsTransform.andThen(parameterStoreConfigTransform));
    }
}