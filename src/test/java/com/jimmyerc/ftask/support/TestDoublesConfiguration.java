package com.jimmyerc.ftask.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Replaces the adapters that talk to external services (SMTP, Supabase Storage), and the clock. */
@TestConfiguration(proxyBeanMethods = false)
public class TestDoublesConfiguration {

	@Bean
	@Primary
	TestClock testClock() {
		return new TestClock();
	}

	@Bean
	@Primary
	RecordingEmailSender recordingEmailSender() {
		return new RecordingEmailSender();
	}

	@Bean
	@Primary
	InMemoryProfilePictureStorage inMemoryProfilePictureStorage() {
		return new InMemoryProfilePictureStorage();
	}

}
