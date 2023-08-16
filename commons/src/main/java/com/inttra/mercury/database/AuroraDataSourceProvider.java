package com.inttra.mercury.database;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;
import io.dropwizard.db.DataSourceFactory;
import io.dropwizard.db.PooledDataSourceFactory;
import io.dropwizard.core.setup.Environment;

import javax.sql.DataSource;

@Singleton
public class AuroraDataSourceProvider implements Provider<DataSource> {
    private final DataSource dataSource;

    @Inject
    public AuroraDataSourceProvider(Environment environment, PooledDataSourceFactory configuration, String name) {
        dataSource = configuration.build(environment.metrics(), name);
    }

    public static AuroraDataSourceProvider getAuroraDataSourceProvider(Environment environment, DataSourceFactory factory) {
        return new AuroraDataSourceProvider(environment, factory, "mysql");
    }

    @Override
    public DataSource get() {
        return dataSource;
    }
}
