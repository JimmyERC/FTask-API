package com.jimmyerc.ftask.shared.infrastructure.mail;

import static org.assertj.core.api.Assertions.assertThat;

import com.jimmyerc.ftask.shared.domain.port.EmailSender;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

class MailTransportSelectionTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withUserConfiguration(Config.class)
			.withPropertyValues("ftask.mail.from=ftask@gmail.com", "ftask.mail.from-name=FTask");

	@Test
	void smtpIsTheDefault() {
		runner.run(context -> assertThat(context.getBean(EmailSender.class)).isInstanceOf(SmtpEmailSender.class));
	}

	@Test
	void gmailApiWhenSelected() {
		runner.withPropertyValues("ftask.mail.transport=gmail-api", "ftask.mail.gmail.client-id=id",
				"ftask.mail.gmail.client-secret=secret", "ftask.mail.gmail.refresh-token=refresh",
				"ftask.mail.gmail.token-uri=https://oauth.test/token", "ftask.mail.gmail.api-uri=https://gmail.test")
				.run(context -> assertThat(context.getBean(EmailSender.class))
						.isInstanceOf(GmailApiEmailSender.class));
	}

	@Test
	void gmailApiWithoutCredentialsFailsAtStartup() {
		runner.withPropertyValues("ftask.mail.transport=gmail-api")
				.run(context -> assertThat(context).hasFailed());
	}

	@Configuration(proxyBeanMethods = false)
	@EnableConfigurationProperties(MailProperties.class)
	@Import({SmtpEmailSender.class, GmailApiEmailSender.class})
	static class Config {

		@Bean
		JavaMailSender javaMailSender() {
			return new JavaMailSenderImpl();
		}

		@Bean
		Clock clock() {
			return Clock.systemUTC();
		}

	}

}
