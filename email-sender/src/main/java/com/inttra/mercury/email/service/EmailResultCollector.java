package com.inttra.mercury.email.service;

import java.util.List;

public interface EmailResultCollector<T>{
	void process(T emailSendResult);
	List<String> getFailedEmailListAsString();
	List<T> getFailedEmailList();
	List<T> getSucceededEmailList();
	long getFailCount();
	long size();
}
