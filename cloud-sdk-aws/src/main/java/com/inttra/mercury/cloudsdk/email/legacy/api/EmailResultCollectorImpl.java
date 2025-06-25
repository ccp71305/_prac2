package com.inttra.mercury.cloudsdk.email.legacy.api;

import com.google.inject.Singleton;
import com.inttra.mercury.cloudsdk.email.model.EmailSendResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Existing implementation used by Inttra applications from email-sender library. 
 * 
 * Implementation of the {@link EmailResultCollector} interface for collecting and processing email send results.
 *
 * <p>This class provides methods to process email, send results, retrieve failed and succeeded email lists,
 * and count the number of failed emails. It uses a list to store the results and provides filtering
 * functionality to categorize the results.</p>
 *
 * <p>Key features:</p>
 * <ul>
 *   <li>Stores email send results in a list.</li>
 *   <li>Provides methods to retrieve failed and succeeded email lists.</li>
 *   <li>Counts the number of failed email results.</li>
 *   <li>Processes and adds new email send results to the list.</li>
 * </ul>
 *
 * <p>Usage:</p>
 * <pre>
 * EmailResultCollectorImpl collector = new EmailResultCollectorImpl();
 * collector.process(emailSendResult);
 * List<String> failedEmails = collector.getFailedEmailListAsString();
 * </pre>
 */
@Singleton
public class EmailResultCollectorImpl implements EmailResultCollector<EmailSendResult> {
	
	private final List<EmailSendResult> sendResultList;
	
	public EmailResultCollectorImpl() {
		
		sendResultList = new ArrayList<>();
	}
	
	/**
	 * Retrieves a list of email addresses that failed to send as strings.
	 *
	 * @return a list of email addresses that failed to send.
	 */
	@Override
	public List<String> getFailedEmailListAsString() {
		return sendResultList.stream()
			.filter(result -> result.getException() != null)
			.map(EmailSendResult::getEmailAddress)
			.toList();
	}
	
	/**
	 * Retrieves a list of failed email send results.
	 *
	 * @return a list of {@link EmailSendResult} objects that failed to send.
	 */
	@Override
	public List<EmailSendResult> getFailedEmailList() {
		return sendResultList.stream()
			.filter(result -> result.getException() != null)
			.toList();
	}
	
	/**
	 * Retrieves a list of succeeded email send results.
	 *
	 * @return a list of {@link EmailSendResult} objects that succeeded in sending.
	 */
	@Override
	public List<EmailSendResult> getSucceededEmailList() {
		return sendResultList.stream()
			.filter(result -> result.getException() == null)
			.toList();
	}
	
	/**
	 * Counts the number of failed email send results.
	 *
	 * @return the count of failed email send results.
	 */
	@Override
	public long getFailCount() {
		return sendResultList.stream()
			.filter(result -> result.getException() != null)
			.count();
	}
	
	/**
	 * Retrieves the total number of email send results stored.
	 *
	 * @return the size of the send result list.
	 */
	@Override
	public long size() {
		return sendResultList.size();
	}
	
	/**
	 * Processes and adds a new email send result to the list.
	 *
	 * @param emailSendResult the email send result to process and add.
	 */
	@Override
	public void process(EmailSendResult emailSendResult) {
		if (emailSendResult != null) {
			sendResultList.add(emailSendResult);
		}
	}
}
