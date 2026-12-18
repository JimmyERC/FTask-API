package com.jimmyerc.ftask.user.infrastructure.storage;

import com.jimmyerc.ftask.shared.domain.exception.ServiceUnavailableException;
import com.jimmyerc.ftask.user.domain.model.ImageFormat;
import com.jimmyerc.ftask.user.domain.port.ProfilePictureStorage;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Talks to the Supabase Storage REST API ({@code /storage/v1}). */
@Component
class SupabaseProfilePictureStorage implements ProfilePictureStorage {

	private static final Logger log = LoggerFactory.getLogger(SupabaseProfilePictureStorage.class);

	private final RestClient client;
	private final SupabaseStorageProperties properties;

	SupabaseProfilePictureStorage(SupabaseStorageProperties properties) {
		this.properties = properties;
		this.client = RestClient.builder()
				.baseUrl(trimTrailingSlash(properties.url()) + "/storage/v1")
				.defaultHeaders(headers -> authenticate(headers, properties.secretKey()))
				.build();
	}

	@Override
	public String store(UUID userId, byte[] content, ImageFormat format) {
		String path = userId + "/" + UUID.randomUUID() + "." + format.extension();
		try {
			client.post()
					.uri("/object/{bucket}/{userId}/{file}", properties.bucket(), userId,
							path.substring(path.indexOf('/') + 1))
					.contentType(MediaType.parseMediaType(format.contentType()))
					.header("x-upsert", "true")
					.body(content)
					.retrieve()
					.toBodilessEntity();
			return path;
		} catch (RestClientException ex) {
			log.error("Could not upload profile picture {}", path, ex);
			throw new ServiceUnavailableException("The image could not be stored, try again later");
		}
	}

	@Override
	public void delete(String path) {
		String[] parts = path.split("/", 2);
		client.delete()
				.uri("/object/{bucket}/{userId}/{file}", properties.bucket(), parts[0], parts[1])
				.retrieve()
				.toBodilessEntity();
	}

	@Override
	public String publicUrl(String path) {
		return trimTrailingSlash(properties.url()) + "/storage/v1/object/public/" + properties.bucket() + "/" + path;
	}

	/**
	 * New secret keys ({@code sb_secret_...}) go only in {@code apikey}; legacy
	 * service_role keys are JWTs and also go in {@code Authorization}.
	 */
	private static void authenticate(HttpHeaders headers, String key) {
		headers.set("apikey", key);
		if (key != null && key.startsWith("eyJ")) {
			headers.setBearerAuth(key);
		}
	}

	private static String trimTrailingSlash(String url) {
		return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
	}

}
