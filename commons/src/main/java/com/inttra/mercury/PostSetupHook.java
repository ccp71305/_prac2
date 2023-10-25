package com.inttra.mercury;

import com.google.inject.Injector;
import com.inttra.mercury.config.ApplicationConfiguration;
import io.dropwizard.core.setup.Environment;

/**
 * Allows additional configuration of an INTTRA server after all named elements
 * (modules, resource, assets, etc.) have been initialized.
 */
@FunctionalInterface
public interface PostSetupHook<T extends ApplicationConfiguration> {
	
	/**
	 * Accepts the server's Dropwizard configuration and environment which
	 * may be inspected/modified as needed. 
	 */
	public void apply(T configuration, Environment environment, Injector injector) throws Exception;
	
}
