package com.inttra.mercury.config;

import io.dropwizard.db.DataSourceFactory;

public interface DatabaseAppConfig {
    void setDataSourceFactory(DataSourceFactory factory);

    DataSourceFactory getDataSourceFactory();
}
