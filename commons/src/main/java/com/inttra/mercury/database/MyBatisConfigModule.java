package com.inttra.mercury.database;

import com.google.inject.Provider;
import com.google.inject.Scopes;
import com.inttra.mercury.config.DatabaseAppConfig;
import io.dropwizard.core.setup.Environment;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.mybatis.guice.datasource.helper.JdbcHelper;

import javax.sql.DataSource;
import java.util.Collection;

public class MyBatisConfigModule<T extends DatabaseAppConfig> extends org.mybatis.guice.MyBatisModule {
    T config;
    Environment environment;
    Collection<Class<?>> mybatisMapperClasses;

    public MyBatisConfigModule(T config, Environment env,
                               Collection<Class<?>> mybatisMapperClasses) {
        this.config = config;
        this.environment = env;
        this.mybatisMapperClasses = mybatisMapperClasses;
    }

    @Override
    protected void initialize() {
        environmentId("development");
        Provider<DataSource> dataSourceProvider = AuroraDataSourceProvider.getAuroraDataSourceProvider(environment,
                config.getDataSourceFactory());
        install(JdbcHelper.MySQL);
        bind(DataSource.class).toProvider(dataSourceProvider).in(Scopes.SINGLETON);
        bindTransactionFactoryType(JdbcTransactionFactory.class);
        addMapperClasses(mybatisMapperClasses);
    }
}
