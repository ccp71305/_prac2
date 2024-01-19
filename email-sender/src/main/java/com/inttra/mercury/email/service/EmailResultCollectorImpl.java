package com.inttra.mercury.email.service;

import com.inttra.mercury.email.model.EmailSendResult;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class EmailResultCollectorImpl implements EmailResultCollector<EmailSendResult> {
	private final List<EmailSendResult> sendResultList;
	
	public EmailResultCollectorImpl() {
		sendResultList = new ArrayList<>();
	}
	
	@Override
	public List<String> getFailedEmailListAsString() {
		return sendResultList.stream()
				.filter(e -> e.getException() != null)
				.map(e-> e.getEmailAddress())
				.collect(Collectors.toList());
	}
	
	@Override
	public List<EmailSendResult> getFailedEmailList() {
		return sendResultList.stream()
				.filter((e-> e.getException() != null))
				.collect(Collectors.toList());
	}

	@Override
	public List<EmailSendResult> getSucceededEmailList() {
		return sendResultList.stream()
				.filter((e-> e.getException() == null))
				.collect(Collectors.toList());
	}

	@Override
	public long getFailCount() {
		return getFailedEmailListAsString().size();
	}
	
	@Override
	public long size() {
		return sendResultList.size();
	}
	
	@Override
	public void process(EmailSendResult emailSendResult) {
		sendResultList.add(emailSendResult);
	}
}
