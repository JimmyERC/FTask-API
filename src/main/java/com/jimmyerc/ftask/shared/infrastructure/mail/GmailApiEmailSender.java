package com.jimmyerc.ftask.shared.infrastructure.mail;

import com.jimmyerc.ftask.shared.domain.exception.ServiceUnavailableException;
import com.jimmyerc.ftask.shared.domain.port.EmailSender;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Sends mail with the Gmail API ({@code users.messages.send}) over HTTPS. The access token comes from
 * the refresh token and is reused until shortly before it expires.
 */
@Component
@ConditionalOnProperty(name = "ftask.mail.transport", havingValue = "gmail-api")
public class GmailApiEmailSender implements EmailSender {

	private static final Logger log = LoggerFactory.getLogger(GmailApiEmailSender.class);
	/** Renew a little before Google's expiry, so a token never dies mid-request. */
	private static final Duration EXPIRY_MARGIN = Duration.ofMinutes(1);

	private final RestClient client;
	private final MailProperties properties;
	private final MailProperties.Gmail gmail;
	private final Clock clock;

	private String accessToken;
	private Instant accessTokenExpiresAt = Instant.MIN;

	@Autowired
	public GmailApiEmailSender(MailProperties properties, Clock clock) {
		this(RestClient.builder(), properties, clock);
	}

	GmailApiEmailSender(RestClient.Builder builder, MailProperties properties, Clock clock) {
		this.properties = properties;
		this.gmail = requireCredentials(properties.gmail());
		this.clock = clock;
		this.client = builder.build();
	}

	@Override
	public void send(EmailMessage message) {
		try {
			client.post()
					.uri(gmail.apiUri() + "/gmail/v1/users/me/messages/send")
					.headers(headers -> headers.setBearerAuth(accessToken()))
					.contentType(MediaType.APPLICATION_JSON)
					.body(Map.of("raw", encode(message)))
					.retrieve()
					.toBodilessEntity();
		} catch (RestClientResponseException ex) {
			log.error("Gmail API rejected the email to {}: {} {}", message.to(), ex.getStatusCode(),
					ex.getResponseBodyAsString());
			throw unavailable();
		} catch (RestClientException | MessagingException | IOException ex) {
			log.error("Could not send email to {}", message.to(), ex);
			throw unavailable();
		}
	}

	private synchronized String accessToken() {
		Instant now = clock.instant();
		if (accessToken != null && now.isBefore(accessTokenExpiresAt)) {
			return accessToken;
		}
		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type", "refresh_token");
		form.add("client_id", gmail.clientId());
		form.add("client_secret", gmail.clientSecret());
		form.add("refresh_token", gmail.refreshToken());
		TokenResponse token;
		try {
			token = client.post()
					.uri(gmail.tokenUri())
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(form)
					.retrieve()
					.body(TokenResponse.class);
		} catch (RestClientResponseException ex) {
			// invalid_grant: the refresh token was revoked or expired (see docs/DEPLOY.md).
			log.error("Google refused the Gmail refresh token: {} {}", ex.getStatusCode(),
					ex.getResponseBodyAsString());
			throw unavailable();
		}
		if (token == null || token.access_token() == null) {
			log.error("Google returned no access token");
			throw unavailable();
		}
		accessToken = token.access_token();
		accessTokenExpiresAt = now.plusSeconds(token.expires_in()).minus(EXPIRY_MARGIN);
		return accessToken;
	}

	/** RFC 2822 message, base64url-encoded as the Gmail API expects. */
	private String encode(EmailMessage message) throws MessagingException, IOException {
		MimeMessage mime = new MimeMessage(Session.getInstance(new Properties()));
		MimeMessageHelper helper = new MimeMessageHelper(mime, StandardCharsets.UTF_8.name());
		helper.setFrom(properties.from(), properties.fromName());
		helper.setTo(message.to());
		helper.setSubject(message.subject());
		helper.setText(message.body());
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		mime.writeTo(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray());
	}

	private static MailProperties.Gmail requireCredentials(MailProperties.Gmail gmail) {
		if (gmail == null || isBlank(gmail.clientId()) || isBlank(gmail.clientSecret())
				|| isBlank(gmail.refreshToken())) {
			throw new IllegalStateException(
					"ftask.mail.transport=gmail-api needs GMAIL_CLIENT_ID, GMAIL_CLIENT_SECRET and GMAIL_REFRESH_TOKEN");
		}
		return gmail;
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static ServiceUnavailableException unavailable() {
		return new ServiceUnavailableException("The email could not be sent, try again later");
	}

	record TokenResponse(String access_token, long expires_in) {
	}

}
