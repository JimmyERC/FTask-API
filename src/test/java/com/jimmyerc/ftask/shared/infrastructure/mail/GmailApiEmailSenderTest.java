package com.jimmyerc.ftask.shared.infrastructure.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.jimmyerc.ftask.shared.domain.exception.ServiceUnavailableException;
import com.jimmyerc.ftask.shared.domain.port.EmailSender.EmailMessage;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GmailApiEmailSenderTest {

	private static final String TOKEN_URI = "https://oauth.test/token";
	private static final String SEND_URI = "https://gmail.test/gmail/v1/users/me/messages/send";
	private static final String TOKEN_JSON = """
			{"access_token": "access-1", "expires_in": 3599, "token_type": "Bearer"}
			""";

	private final MutableClock clock = new MutableClock(Instant.parse("2026-12-21T12:00:00Z"));
	private MockRestServiceServer server;
	private GmailApiEmailSender sender;
	private final List<String> rawMessages = new ArrayList<>();

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder();
		server = MockRestServiceServer.bindTo(builder).build();
		sender = new GmailApiEmailSender(builder, properties("id", "secret", "refresh"), clock);
	}

	@Test
	void sendsTheMessageWithAnAccessTokenFromTheRefreshToken() {
		expectToken(TOKEN_JSON);
		expectSend("access-1");

		sender.send(new EmailMessage("jimmy@example.com", "Tu código: 123456", "Hola, tu código es 123456"));

		server.verify();
		String mime = new String(Base64.getUrlDecoder().decode(rawMessages.getFirst()), StandardCharsets.UTF_8);
		assertThat(mime).contains("To: jimmy@example.com").contains("From: FTask <ftask@gmail.com>")
				.contains("Subject: =?UTF-8?");
	}

	@Test
	void reusesTheAccessTokenUntilItIsAboutToExpire() {
		expectToken(TOKEN_JSON);
		expectSend("access-1");
		expectSend("access-1");
		expectToken("""
				{"access_token": "access-2", "expires_in": 3599}
				""");
		expectSend("access-2");

		sender.send(message());
		clock.advance(Duration.ofMinutes(30));
		sender.send(message());
		clock.advance(Duration.ofMinutes(29));
		sender.send(message());

		server.verify();
	}

	@Test
	void aRevokedRefreshTokenMeansServiceUnavailable() {
		server.expect(once(), requestTo(TOKEN_URI))
				.andRespond(withBadRequest().contentType(MediaType.APPLICATION_JSON)
						.body("{\"error\": \"invalid_grant\"}"));

		assertThatThrownBy(() -> sender.send(message())).isInstanceOf(ServiceUnavailableException.class);
	}

	@Test
	void aGmailErrorMeansServiceUnavailable() {
		expectToken(TOKEN_JSON);
		server.expect(once(), requestTo(SEND_URI)).andRespond(withServerError());

		assertThatThrownBy(() -> sender.send(message())).isInstanceOf(ServiceUnavailableException.class);
	}

	@Test
	void refusesToStartWithoutCredentials() {
		assertThatThrownBy(() -> new GmailApiEmailSender(RestClient.builder(), properties("id", "", "refresh"), clock))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("GMAIL_CLIENT_SECRET");
	}

	private void expectToken(String json) {
		server.expect(once(), requestTo(TOKEN_URI))
				.andExpect(method(HttpMethod.POST))
				.andExpect(content().formDataContains(java.util.Map.of("grant_type", "refresh_token",
						"client_id", "id", "client_secret", "secret", "refresh_token", "refresh")))
				.andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
	}

	private void expectSend(String accessToken) {
		server.expect(once(), requestTo(SEND_URI))
				.andExpect(method(HttpMethod.POST))
				.andExpect(header("Authorization", "Bearer " + accessToken))
				.andExpect(request -> {
					Matcher raw = Pattern.compile("\"raw\"\\s*:\\s*\"([^\"]+)\"")
							.matcher(request.getBody().toString());
					assertThat(raw.find()).isTrue();
					rawMessages.add(raw.group(1));
				})
				.andRespond(withSuccess("{\"id\": \"m1\"}", MediaType.APPLICATION_JSON));
	}

	private static EmailMessage message() {
		return new EmailMessage("jimmy@example.com", "Asunto", "Cuerpo");
	}

	private static MailProperties properties(String clientId, String clientSecret, String refreshToken) {
		return new MailProperties("ftask@gmail.com", "FTask", "gmail-api",
				new MailProperties.Gmail(clientId, clientSecret, refreshToken, TOKEN_URI, "https://gmail.test"));
	}

	private static final class MutableClock extends Clock {

		private Instant now;

		MutableClock(Instant now) {
			this.now = now;
		}

		void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public Instant instant() {
			return now;
		}

		@Override
		public ZoneOffset getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(java.time.ZoneId zone) {
			return this;
		}

	}

}
