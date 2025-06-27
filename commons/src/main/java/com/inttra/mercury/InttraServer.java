package com.inttra.mercury;

import com.codahale.metrics.health.HealthCheck;
import com.google.inject.Guice;
import com.google.inject.Injector;
import com.google.inject.Module;
import com.inttra.mercury.auth.AuthenticationFilter;
import com.inttra.mercury.config.ApplicationConfiguration;
import com.inttra.mercury.config.ConfigProcessingServerCommand;
import com.inttra.mercury.config.CustomConfigurationFactoryFactory;
import com.inttra.mercury.config.DatabaseAppConfig;
import com.inttra.mercury.controller.MercuryDefaultExceptionMapper;
import com.inttra.mercury.controller.MercuryWebApplicationExceptionMapper;
import com.inttra.mercury.filters.CORSCustomFilter;
import com.inttra.mercury.filters.MercuryRequestLoggingFilter;
import com.inttra.mercury.health.AppHealthCheck;
import com.inttra.mercury.health.DatabaseHealthCheck;
import com.inttra.mercury.module.ApplicationConfigurationInjector;
import com.inttra.mercury.module.JerseyClientModule;
import com.inttra.mercury.resources.InttraServerResource;
import io.dropwizard.core.ConfiguredBundle;
import io.dropwizard.core.Application;
import io.dropwizard.core.cli.CheckCommand;
import io.dropwizard.core.cli.Command;
import io.dropwizard.servlets.tasks.Task;
import io.dropwizard.core.setup.Bootstrap;
import io.dropwizard.core.setup.Environment;
import lombok.Builder;
import lombok.Singular;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.jetty.servlets.DoSFilter;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.ext.ExceptionMapper;
import java.util.ArrayList;
import java.util.EventListener;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Inttra Server
 * <p>
 * Opinionated configuration of Dropwizard with defaults specific to Inttra deployment and infrastructure to enable
 * rapid bootstrapping of new apps.
 * <p>
 * Feature Highlights
 * Security:
 * - Basic DoS Filter
 * - Secured Resources via Authentication Filter
 * - Automatic injection of secrets from AWS SSM store.
 * Replace secret values in yaml with ${awsps:/inttra/[env]/[app]/[secret_name]}
 * - Custom CORS Filter
 * <p>
 * Ops:
 * - Basic Healthcheck/Ping
 * - Database Healthcheck for Aurora users.
 * - Datadog monitoring through configuration
 * <p>
 * Resources:
 * - Default Jersey Client
 * - Optional configs for Elasticsearch, Database, etc.. see com.inttra.mercury.config package.
 */
@Slf4j
public class InttraServer<T extends ApplicationConfiguration> extends Application<T> {

    private static final String HEALTH_CHECK_BASIC_FUNCTIONALITY = "Basic functionality";
    private static final String DATABASE_HEALTH_CHECK = "Database Health Check";


    private Injector injector;
    private T config;
    private Environment environment;

    private List<Module> guiceModules;
    private List<BiFunction<? super T, Environment, Module>> moduleGenerators;
    private List<Class<?>> resources;
    private List<Command> commands;
    private List<Task> tasks;
    private HashMap<String, Class<? extends HealthCheck>> healthCheckMap;
    private Class<T> configurationClass;
    private List<ExceptionMapper> exceptionMappers;
    private List<ConfiguredBundle> bundles;
    private List<PostSetupHook<T>> postSetupHooks;

    /**
     * For Testing, Dropwizard Apprule requires a default constructor.
     */
    public InttraServer() {
        super();
    }

    @Builder
    public InttraServer(List<Module> guiceModules,
                        @Singular List<BiFunction<? super T, Environment, Module>> moduleGenerators,
                        @Singular List<Class<?>> resources,
                        @Singular List<Command> commands,
                        @Singular List<Task> tasks,
                        HashMap<String, Class<? extends HealthCheck>> healthCheckMap,
                        Class<T> configurationClass,
                        List<ExceptionMapper> exceptionMappers,
                        @Singular List<ConfiguredBundle> bundles,
                        @Singular List<PostSetupHook<T>> postSetupHooks) {
        this.guiceModules = guiceModules;
        this.moduleGenerators = moduleGenerators;
        this.resources = resources;
        this.commands = commands;
        this.tasks = tasks;
        this.healthCheckMap = healthCheckMap;
        this.configurationClass = configurationClass;
        this.exceptionMappers = exceptionMappers;
        this.bundles = bundles;
        this.postSetupHooks = postSetupHooks;
    }

    @Override
    public void initialize(Bootstrap<T> bootstrap) {
        setupConfigurationFactoryFactory(bootstrap);
        if (bundles != null) {
        	for (ConfiguredBundle bundle : bundles) {
        		bootstrap.addBundle(bundle);
        	}
        }
        super.initialize(bootstrap);
    }

    protected void setupConfigurationFactoryFactory(Bootstrap<T> bootstrap) {
        bootstrap.setConfigurationFactoryFactory(new CustomConfigurationFactoryFactory<>(
                configurationClass));
        //bootstrap.getObjectMapper().registerSubtypes(ExternalHttpAppenderFactory.class);
    }

    @Override
    protected void addDefaultCommands(Bootstrap<T> bootstrap) {
        bootstrap.addCommand(new ConfigProcessingServerCommand<>(this));
        bootstrap.addCommand(new CheckCommand<>(this));
        if (commands != null) {
            commands.forEach(bootstrap::addCommand);
        }
    }

    /**
     * Starts the instance of the service.
     *
     * @param configuration Unused.
     * @param environment   Operating environment in which the jersey web service is registered.
     * @throws Exception if something goes wrong.
     */
    @Override
    public void run(T configuration, Environment environment) throws Exception {
        this.config = configuration;
        this.environment = environment;

        // These calls have to be first, for any method following that depends on Guice
        configureDependencyInjection(configuration, environment);

        configureSecurity(environment);
        registerJerseyClient();
        registerFilters();
        registerExceptions();
        registerResources(resources);
        registerHealthChecks(healthCheckMap);
        registerTasks(tasks);
        
        if (postSetupHooks != null) {
        	for (PostSetupHook<T> postSetupHook : postSetupHooks) {
        		postSetupHook.apply(configuration, environment, injector);
        	}
        }
    }

    private void configureDependencyInjection(T configuration, Environment environment) {
        if (guiceModules == null) {
            guiceModules = new ArrayList<>();
        }

        guiceModules.add(new JerseyClientModule(configuration, environment));

        for (BiFunction<? super T, Environment, Module> moduleFunction : moduleGenerators) {
            Module m = moduleFunction.apply(configuration, environment);
            guiceModules.add(m);
        }

        guiceModules.add(new ApplicationConfigurationInjector<>(configuration, configurationClass));

        injector = Guice.createInjector(guiceModules);

        environment.servlets().addServletListeners((EventListener) new ServletContextListener(injector));
    }

    private void configureSecurity(Environment environment) {
        // Jetty defaults to 200KB Post Size w/ 1000 Keys max:
        // http://www.eclipse.org/jetty/documentation/9.4.x/configuring-form-size.html

        // DoS filter
        // http://www.eclipse.org/jetty/documentation/9.4.x/dos-filter.html
        environment.servlets().addFilter("DoSFilter", DoSFilter.class);

        // Auth filter
        environment.jersey().register(injector.getInstance(AuthenticationFilter.class));
        environment.jersey().register(RolesAllowedDynamicFeature.class);
    }

    private void registerJerseyClient() {
        environment.jersey().register(injector.getInstance(Client.class));
    }

    private void registerFilters() {
        environment.jersey().register(CORSCustomFilter.class);
        environment.jersey().register(MercuryRequestLoggingFilter.class);
    }

    private void registerExceptions() {
        environment.jersey().register(MercuryDefaultExceptionMapper.class);
        environment.jersey().register(MercuryWebApplicationExceptionMapper.class);
        if (exceptionMappers != null) {
            for (ExceptionMapper exceptionMapper : exceptionMappers) {
                environment.jersey().register(exceptionMapper);
            }
        }
    }

    private void registerResources(List<Class<?>> resourceList) {
        environment.jersey().register(injector.getInstance(InttraServerResource.class));
        if (resourceList != null) {
            for (Class<?> resource : resourceList) {
                environment.jersey().register(injector.getInstance(resource));
            }
        }
    }

    private void registerHealthChecks(HashMap<String, Class<? extends HealthCheck>> healthCheckMap) {
        environment.healthChecks()
                .register(HEALTH_CHECK_BASIC_FUNCTIONALITY, injector.getInstance(
                        AppHealthCheck.class));

        if (config instanceof DatabaseAppConfig) {
            environment.healthChecks()
                    .register(DATABASE_HEALTH_CHECK, injector.getInstance(DatabaseHealthCheck.class));
        }

        if (null != healthCheckMap) {
            for (Map.Entry<String, Class<? extends HealthCheck>> healthCheck : healthCheckMap.
                    entrySet()) {
                environment.healthChecks().register(healthCheck.getKey(), injector.getInstance(
                        healthCheck.getValue()));
            }
        }
    }

    private void registerTasks(List<Task> taskList) {
        if (taskList != null) {
            for (Task task : taskList) {
                Task task1 = injector.getInstance(task.getClass());
                environment.admin().addTask(task1);
            }
        }
    }

    public T getConfiguration() {
        return config;
    }

    public Injector getInjector() {
        return injector;
    }

    public Environment getEnvironment() {
        return environment;
    }

}
