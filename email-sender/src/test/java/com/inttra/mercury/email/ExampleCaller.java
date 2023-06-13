package com.inttra.mercury.email;

import com.amazonaws.services.simpleemail.AmazonSimpleEmailService;
import com.amazonaws.services.simpleemail.AmazonSimpleEmailServiceClient;
import com.inttra.mercury.email.service.EmailTemplatesLoader;
import com.inttra.mercury.email.service.HandlebarsTemplateEmailSender;
import com.inttra.mercury.email.service.RawEmailSender;
import com.inttra.mercury.email.service.SimpleEmailSender;
import com.inttra.mercury.email.service.TemplateEmailSender;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Example of how to call template email API
 */
public class ExampleCaller {

    AmazonSimpleEmailService amazonSimpleEmailService = AmazonSimpleEmailServiceClient.builder()
        .build();
    SimpleEmailSender simpleEmailSender = new SimpleEmailSender(amazonSimpleEmailService);
    RawEmailSender rawEmailSender = new RawEmailSender(amazonSimpleEmailService);
    EmailTemplatesLoader emailTemplatesLoader = new EmailTemplatesLoader();
    TemplateEmailSender templateEmailSender = new HandlebarsTemplateEmailSender(simpleEmailSender, rawEmailSender, emailTemplatesLoader);

    public ExampleCaller() throws Exception {
    }

    public void send() {
        Map<String, Object> vars = new HashMap<>();
        // default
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

        List<String> s = new ArrayList<>();
        s.add("xin.wang@inttra.com");
        s.add("bad");

        templateEmailSender.sendTemplateEmail("ExampleTemplate", s, vars);
    }

//    public static void main(String[] args) throws Exception {
//        ExampleCaller exampleCaller = new ExampleCaller();
//        exampleCaller.send();
//    }

}
