package com.inttra.mercury.cloudsdk.email.legacy.api;

import java.util.List;

/**
 * Existing interface referenced in Inttra applications from the email-sender library
 * A generic interface for collecting and processing email send results.
 *
 * <p>This interface defines methods for handling email send results, including processing results,
 * retrieving failed and succeeded email lists, counting failed results, and determining the total size
 * of the result collection.</p>
 *
 * <p>Type Parameter:</p>
 * <ul>
 *   <li><code>T</code> - The type of email send result objects handled by the collector.</li>
 * </ul>
 *
 * <p>Key methods:</p>
 * <ul>
 *   <li><code>process(T emailSendResult)</code> - Processes and adds a new email send result.</li>
 *   <li><code>getFailedEmailListAsString()</code> - Retrieves a list of failed email addresses as strings.</li>
 *   <li><code>getFailedEmailList()</code> - Retrieves a list of failed email send result objects.</li>
 *   <li><code>getSucceededEmailList()</code> - Retrieves a list of succeeded email send result objects.</li>
 *   <li><code>getFailCount()</code> - Counts the number of failed email send results.</li>
 *   <li><code>size()</code> - Retrieves the total number of email send results stored.</li>
 * </ul>
 */
public interface EmailResultCollector<T>{
	void process(T emailSendResult);
	List<String> getFailedEmailListAsString();
	List<T> getFailedEmailList();
	List<T> getSucceededEmailList();
	long getFailCount();
	long size();
}
