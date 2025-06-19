package com.inttra.mercury.cloudsdk.email.api;

import com.inttra.mercury.cloudsdk.email.model.EmailRequest;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;
import java.util.Map;

public interface RawEmailSender {
    EmailSendResult sendEmail(EmailRequest emailRequest, Map<String, Object> vars);
}