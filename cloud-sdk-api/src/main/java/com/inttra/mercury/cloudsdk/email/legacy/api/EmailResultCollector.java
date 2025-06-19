package com.inttra.mercury.cloudsdk.email.legacy.api;

import java.util.List;

public interface EmailResultCollector<T>{
	void process(T emailSendResult);
	List<String> getFailedEmailListAsString();
	List<T> getFailedEmailList();
	List<T> getSucceededEmailList();
	long getFailCount();
	long size();
}
