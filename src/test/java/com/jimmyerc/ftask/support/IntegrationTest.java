package com.jimmyerc.ftask.support;

import com.jayway.jsonpath.JsonPath;
import com.jimmyerc.ftask.TestcontainersConfiguration;
import java.io.UnsupportedEncodingException;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Full application against a PostgreSQL container; every test starts with an empty database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, TestDoublesConfiguration.class})
public abstract class IntegrationTest {

	protected static final String PASSWORD = "Secreta123";

	@Autowired
	protected MockMvcTester mvc;

	@Autowired
	protected JdbcTemplate jdbc;

	@Autowired
	protected RecordingEmailSender emails;

	@Autowired
	protected InMemoryProfilePictureStorage storage;

	@Autowired
	protected TestClock clock;

	@BeforeEach
	void resetState() {
		jdbc.execute("TRUNCATE TABLE users CASCADE");
		emails.clear();
		storage.clear();
		clock.reset();
	}

	protected MvcTestResult post(String uri, String json) {
		return mvc.post().uri(uri).contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	protected MvcTestResult register(String email) {
		return post("/api/v1/auth/register", """
				{"email": "%s", "username": "jimmy", "password": "%s", "timezone": "America/El_Salvador"}
				""".formatted(email, PASSWORD));
	}

	protected void registerVerified(String email) {
		register(email);
		post("/api/v1/auth/verify-email", codeJson(email, emails.lastCodeSentTo(email)));
	}

	protected MvcTestResult login(String email, String password) {
		return post("/api/v1/auth/login", """
				{"email": "%s", "password": "%s"}
				""".formatted(email, password));
	}

	/** Registers, verifies and logs in; returns the token response. */
	protected MvcTestResult signedIn(String email) {
		registerVerified(email);
		return login(email, PASSWORD);
	}

	protected String accessTokenOf(String email) {
		return json(signedIn(email), "$.accessToken");
	}

	protected static String bearer(String accessToken) {
		return "Bearer " + accessToken;
	}

	protected static String codeJson(String email, String code) {
		return """
				{"email": "%s", "code": "%s"}
				""".formatted(email, code);
	}

	protected static String refreshJson(String refreshToken) {
		return """
				{"refreshToken": "%s"}
				""".formatted(refreshToken);
	}

	protected static <T> T json(MvcTestResult result, String path) {
		try {
			return JsonPath.read(result.getResponse().getContentAsString(), path);
		} catch (UnsupportedEncodingException ex) {
			throw new IllegalStateException(ex);
		}
	}

	protected static String authorization() {
		return HttpHeaders.AUTHORIZATION;
	}

}
