package com.inttra.mercury.email.service;

import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.model.Body;
import com.amazonaws.services.simpleemail.model.Content;
import com.amazonaws.services.simpleemail.model.Destination;
import com.amazonaws.services.simpleemail.model.Message;
import com.amazonaws.services.simpleemail.model.SendEmailRequest;
import com.amazonaws.services.simpleemail.model.SendEmailResult;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(MockitoJUnitRunner.Silent.class)
public class TemplateEmailSenderTest {

    @Mock
    AmazonSimpleEmailService amazonSimpleEmailService;

    SimpleEmailSender simpleEmailSender;

    EmailTemplatesLoader emailTemplatesLoader;

    TemplateEmailSender templateEmailSender;

    @Rule
    public ExpectedException expectedEx = ExpectedException.none();

    @Before
    public void setUp() throws Exception {
        simpleEmailSender = new SimpleEmailSender(amazonSimpleEmailService);
        emailTemplatesLoader = new EmailTemplatesLoader();
        templateEmailSender = new HandlebarsTemplateEmailSender(simpleEmailSender, null, emailTemplatesLoader);

        when(amazonSimpleEmailService.sendEmail(any())).thenReturn(new SendEmailResult().withMessageId("messageId"));
    }

    @Test
    public void testSendVariableNull() {
        // expected
        Body body = new Body()
            .withText(new Content().withData("Hello ! You have listed the following people as your friends:\n"))
            .withHtml(new Content().withData("<h1>Hello !</h1><p>You have listed the following people as your friends:</p><ul></ul>"));
        SendEmailRequest request = new SendEmailRequest()
            .withSource("Xin Wang <example@alpha.inttra.com>")
            .withDestination(new Destination()
                .withToAddresses(new String[]{"xin.wang@inttra.com"}))
            .withMessage(new Message()
                .withSubject(new Content().withData("'s Subscription Preferences"))
                .withBody(body));

        // send request
        templateEmailSender.sendTemplateEmail("ExampleTemplate", "xin.wang@inttra.com", "xin", null);

        // verify
        verify(amazonSimpleEmailService).sendEmail(request);
    }

    @Test
    public void testEmptyDestination() {
        // expected
        Body body = new Body()
            .withText(new Content().withData("Hello ! You have listed the following people as your friends:\n"))
            .withHtml(new Content().withData("<h1>Hello !</h1><p>You have listed the following people as your friends:</p><ul></ul>"));
        SendEmailRequest request = new SendEmailRequest()
            .withSource("Xin Wang <example@alpha.inttra.com>")
            .withDestination(new Destination()
                .withToAddresses(new String[]{"xin.wang@inttra.com"}))
            .withMessage(new Message()
                .withSubject(new Content().withData("'s Subscription Preferences"))
                .withBody(body));

        // send request
        templateEmailSender.sendTemplateEmail("ExampleTemplate", "xin.wang@inttra.com", "xin", null);

        // verify
        verify(amazonSimpleEmailService).sendEmail(request);
    }

    @Test(expected = IllegalArgumentException.class)
    public void testWithTemplateNotExist() {
        // expected
        Body body = new Body()
            .withText(new Content().withData("Hello ! You have listed the following people as your friends:\n"))
            .withHtml(new Content().withData("<h1>Hello !</h1><p>You have listed the following people as your friends:</p><ul></ul>"));
        SendEmailRequest request = new SendEmailRequest()
            .withSource("Xin Wang <example@alpha.inttra.com>")
            .withDestination(new Destination()
                .withToAddresses(new String[]{"xin <null>"}))
            .withMessage(new Message()
                .withSubject(new Content().withData("'s Subscription Preferences"))
                .withBody(body));

        // send request
        templateEmailSender.sendTemplateEmail("NotExistTemplateName", null, "xin", null);

    }

    @Test
    public void testSendEmailAsExpectedContent() {
        // expected
        Body body = new Body()
            .withText(new Content().withData("Hello xin wang! You have listed the following people as your friends:\n" +
                "- Jacky Chen\n" +
                "- Jet Li\n" +
                "- Bruce Lee\n"))
            .withHtml(new Content().withData("<h1>Hello xin wang!</h1><p>You have listed the following people as your friends:</p><ul><li>Jacky Chen</li><li>Jet Li</li><li>Bruce Lee</li></ul>"));
        SendEmailRequest request = new SendEmailRequest()
            .withSource("Xin Wang <example@alpha.inttra.com>")
            .withDestination(new Destination()
                .withToAddresses(new String[]{"xin.wang@inttra.com"}))
            .withMessage(new Message()
                .withSubject(new Content().withData("xin's Subscription Preferences"))
                .withBody(body));

        // send request
        Map<String, Object> vars = new HashMap<>();
        vars.put("firstName", "xin");
        vars.put("lastName", "wang");
        Map<String, Object> jacky = new HashMap<>();
        jacky.put("firstName", "Jacky");
        jacky.put("lastName", "Chen");
        Map<String, Object> jet = new HashMap<>();
        jet.put("firstName", "Jet");
        jet.put("lastName", "Li");
        Map<String, Object> bruce = new HashMap<>();
        bruce.put("firstName", "Bruce");
        bruce.put("lastName", "Lee");
        vars.put("friends", Arrays.asList(jacky, jet, bruce));
        templateEmailSender.sendTemplateEmail("ExampleTemplate", "xin.wang@inttra.com", "xin", vars);

        // verify
        verify(amazonSimpleEmailService).sendEmail(request);
    }
}
