package com.jimmyerc.ftask.shared.infrastructure.mail;

import com.jimmyerc.ftask.shared.domain.exception.ServiceUnavailableException;
import com.jimmyerc.ftask.shared.domain.port.EmailSender;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/** Default transport; Mailpit in dev. */
@Component
@ConditionalOnProperty(name = "ftask.mail.transport", havingValue = "smtp", matchIfMissing = true)
public class SmtpEmailSender implements EmailSender {

	private static final Logger log = LoggerFactory.getLogger(SmtpEmailSender.class);

	private final JavaMailSender mailSender;
	private final MailProperties properties;

	public SmtpEmailSender(JavaMailSender mailSender, MailProperties properties) {
		this.mailSender = mailSender;
		this.properties = properties;
	}

	@Override
	public void send(EmailMessage message) {
		try {
			MimeMessage mime = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(mime, StandardCharsets.UTF_8.name());
			helper.setFrom(properties.from(), properties.fromName());
			helper.setTo(message.to());
			helper.setSubject(message.subject());
			helper.setText(message.body());
			mailSender.send(mime);
		} catch (MailException | MessagingException | UnsupportedEncodingException ex) {
			log.error("Could not send email to {}", message.to(), ex);
			throw new ServiceUnavailableException("The email could not be sent, try again later");
		}
	}

}
