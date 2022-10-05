package com.inttra.mercury;

import com.google.inject.Injector;
import com.google.inject.servlet.GuiceServletContextListener;

public class ServletContextListener extends GuiceServletContextListener{

    private final Injector injector;

    public ServletContextListener(Injector injector) {
        this.injector = injector;
    }

    @Override
    protected Injector getInjector() {
        return injector;
    }
}
