package com.inttra.mercury.rest;

import com.google.common.collect.ImmutableList;
import com.inttra.mercury.config.ApplicationConfiguration;
import com.inttra.mercury.config.ServiceDefinition;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@RunWith(MockitoJUnitRunner.class)
public class ServiceLocatorTest {

    private static final String SERVICE_NAME = "service-to-find";
    private static final String SERVICE_URI = "/some/uri";

    @Mock
    private ApplicationConfiguration configuration;

    private ServiceLocator serviceLocator;


    @Before
    public void setUp() throws Exception {
        final ServiceDefinition sd1 = new ServiceDefinition(SERVICE_NAME, SERVICE_URI);
        given(configuration.getServiceDefinitions()).willReturn(ImmutableList.of(sd1));
        serviceLocator = new ServiceLocator(configuration);
    }

    @Test
    public void findServiceUri_shouldReturnEmptyOptionalIfNotFound() {
        // when
        final Optional<ServiceDefinition> service = serviceLocator.findService("some-service");

        // then
        assertThat(service.isPresent()).isFalse();
    }

    @Test
    public void findServiceUri_shouldReturnServiceDefinition() {
        // when
        final Optional<ServiceDefinition> service = serviceLocator.findService(SERVICE_NAME);

        // then
        assertThat(service.isPresent()).isTrue();
        final ServiceDefinition serviceDefinition = service.get();
        assertThat(serviceDefinition.getName()).isEqualTo(SERVICE_NAME);
        assertThat(serviceDefinition.getUri()).isEqualTo(SERVICE_URI);

    }

}