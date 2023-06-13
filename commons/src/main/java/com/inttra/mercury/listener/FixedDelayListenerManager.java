package com.inttra.mercury.listener;

import com.google.inject.Inject;
import io.dropwizard.lifecycle.Managed;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class FixedDelayListenerManager implements Managed {

    private final Listener listener;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor();
    private final int delayValue;
    private final TimeUnit delayUnit;

    @Inject
    public FixedDelayListenerManager(Listener listener, int delayValue, TimeUnit delayUnit) {
        this.listener = listener;
        this.delayValue = delayValue;
        this.delayUnit = delayUnit;
    }

    @Override
    public void start() throws Exception {
        executor.scheduleWithFixedDelay(listener::startup, 0, delayValue, delayUnit);
    }

    @Override
    public void stop() throws Exception {
        listener.shutdown();
        executor.shutdown();
    }
}
