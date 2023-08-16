package com.inttra.mercury.email.module;

import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.AmazonSimpleEmailServiceClient;
import com.amazonaws.services.simpleemail.AmazonSimpleEmailServiceClientBuilder;
import com.google.inject.AbstractModule;
import com.inttra.mercury.email.service.HandlebarsTemplateEmailSender;
import com.inttra.mercury.email.service.TemplateEmailSender;
import io.dropwizard.core.setup.Environment;

public class EmailSenderModule extends AbstractModule {

    private final EmailSenderConfig config;
    private final Environment environment;

    public EmailSenderModule(EmailSenderConfig config, Environment environment) {
        this.config = config;
        this.environment = environment;
    }

    @Override
    protected void configure() {

        AmazonSimpleEmailService amazonSimpleEmailService = AmazonSimpleEmailServiceClientBuilder.defaultClient();
        bind(AmazonSimpleEmailService.class).toInstance(amazonSimpleEmailService);
        bind(TemplateEmailSender.class).to(HandlebarsTemplateEmailSender.class);
    }
}
