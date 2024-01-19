package com.inttra.mercury.email.service;

import com.inttra.mercury.email.model.EmailSendResult;
import lombok.Builder;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.Value;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class EmailResultCollectorTest {
	
	@Test
	public void process() {
		EmailResultCollector<EmailSendResult> collector = new EmailResultCollectorImpl();
		assertCollectorUnProcessed(collector);
		
		EmailSendResult emailException = buildEmailFailures("callProdSupprt@e2open.com");
		
		collector.process(emailException);
		assertThat(collector.getFailedEmailListAsString().size()).isEqualTo(1);
	}
	
	@Test
	public void getFailedEmailList() {
		EmailResultCollector<EmailSendResult> collector = new EmailResultCollectorImpl();
		assertCollectorUnProcessed(collector);
		
		EmailSendResult one = buildEmailFailures("callProdSupprt@e2open.com");
		EmailSendResult two = buildEmailFailures("secondLineProdSupport@e2open.com");
		
		process(collector, one, two);
		
		assertThat(collector.getFailedEmailListAsString().size()).isEqualTo(2);
		assertThat(collector.getFailedEmailListAsString()).contains("callProdSupprt@e2open.com",
				"secondLineProdSupport@e2open.com");
	}
	
	@Test
	public void getFailCount() {
		EmailResultCollector<EmailSendResult> collector = new EmailResultCollectorImpl();
		EmailSendResult one = buildEmailFailures("callProdSupprt@e2open.com");
		EmailSendResult two = buildEmailFailures("secondLineProdSupport@e2open.com");
		EmailSendResult success = buildEmailSuccess();
		
		process(collector, one, two, success);
		
		assertThat(collector.getFailCount()).isEqualTo(2);
	}
	
	@Test
	public void getTotalCount() {
		EmailResultCollector<EmailSendResult> collector = new EmailResultCollectorImpl();
		
		EmailSendResult successOne = buildEmailSuccess();
		EmailSendResult successTwo = buildEmailSuccess();
		EmailSendResult fail = buildEmailFailures("callProdSupprt@e2open.com");
		
		process(collector, successOne, successTwo, fail);
		
		assertThat(collector.size()).isEqualTo(3);
	}
	
	@Test
	public void testForGenericType() {
		EmailResultCollector<SomeOtherEmailSendResult> collector = new DummyEmailProcessor();
		SomeOtherEmailSendResult one = buildSomeOtherType();
		SomeOtherEmailSendResult two = buildSomeOtherType();
		SomeOtherEmailSendResult three = buildSomeOtherType();
		
		process(collector, one, two, three);
		
		assertThat(collector.size()).isEqualTo(3);
	}
	
	private <T> void process(EmailResultCollector<T> collector, T... results) {
		for (T result : results) {
			collector.process(result);
		}
	}
	
	private void assertCollectorUnProcessed(EmailResultCollector<EmailSendResult> collector) {
		assertThat(collector.getFailedEmailListAsString()).isNotNull();
		assertThat(collector.getFailedEmailListAsString().size()).isEqualTo(0);
		
	}
	
	private EmailSendResult buildEmailFailures(String emailAddress) {
		return EmailSendResult.builder()
				.exception(new RuntimeException("email server blew"))
				.emailAddress(emailAddress)
				.build();
	}
	
	private EmailSendResult buildEmailSuccess() {
		return EmailSendResult.builder()
				.messageId(UUID.randomUUID().toString())
				.build();
	}
	
	private SomeOtherEmailSendResult buildSomeOtherType() {
		return SomeOtherEmailSendResult.builder()
				.emailAddress("abc@e2open.com")
				.messageId(UUID.randomUUID().toString())
				.exception(new RuntimeException("some thing went wrong"))
				.build();
	}
	
	
	@Builder
	@Value
	@Data
	@Getter
	@Setter
	static class SomeOtherEmailSendResult {
		
		String messageId;
		
		String emailAddress;
		
		Exception exception;
		
	}
	
	static class DummyEmailProcessor implements EmailResultCollector<SomeOtherEmailSendResult> {
		private final List<SomeOtherEmailSendResult> collectorList;
		
		DummyEmailProcessor() {
			this.collectorList = new ArrayList<>();
		}
		
		@Override
		public void process(SomeOtherEmailSendResult emailSendResult) {
			collectorList.add(emailSendResult);
		}
		
		@Override
		public List<String> getFailedEmailListAsString() {
			throw new UnsupportedOperationException("not implemented");
		}
		
		@Override
		public List<SomeOtherEmailSendResult> getFailedEmailList() {
			throw new UnsupportedOperationException("not implemented");
		}

		@Override
		public List<SomeOtherEmailSendResult> getSucceededEmailList() {
			throw new UnsupportedOperationException("not implemented");
		}

		@Override
		public long getFailCount() {
			throw new UnsupportedOperationException("not implemented");
		}
		
		@Override
		public long size() {
			return collectorList.size();
		}
	}
}// eof
