package com.inttra.mercury.cloudsdk.email.legacy.api;

import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Singleton
public class EmailResultCollectorImpl implements EmailResultCollector<EmailSendResult> {
	
	private final List<EmailSendResult> sendResultList;
	
	public EmailResultCollectorImpl() {
		
		sendResultList = new ArrayList<>();
	}
	
	@Override
	public List<String> getFailedEmailListAsString() {
		return sendResultList.stream()
			.filter(result -> result.getException() != null)
			.map(EmailSendResult::getEmailAddress)
			.collect(Collectors.toUnmodifiableList());
	}
	
	@Override
	public List<EmailSendResult> getFailedEmailList() {
		return sendResultList.stream()
			.filter(result -> result.getException() != null)
			.collect(Collectors.toUnmodifiableList());
	}
	
	@Override
	public List<EmailSendResult> getSucceededEmailList() {
		return sendResultList.stream()
			.filter(result -> result.getException() == null)
			.collect(Collectors.toUnmodifiableList());
	}
	
	@Override
	public long getFailCount() {
		return sendResultList.stream()
			.filter(result -> result.getException() != null)
			.count();
	}
	
	
	@Override
	public long size() {
		return sendResultList.size();
	}
	
	@Override
	public void process(EmailSendResult emailSendResult) {
		if (emailSendResult != null) {
			sendResultList.add(emailSendResult);
		}
	}
}
