package com.jimmyerc.ftask.user.application;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.model.ImageFormat;
import com.jimmyerc.ftask.user.domain.model.User;
import com.jimmyerc.ftask.user.domain.port.ProfilePictureStorage;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfilePictureUseCase {

	public static final int MAX_SIZE_BYTES = 2 * 1024 * 1024;

	private static final Logger log = LoggerFactory.getLogger(ProfilePictureUseCase.class);

	private final UserRepository users;
	private final ProfilePictureStorage storage;
	private final UserProfileAssembler assembler;
	private final Clock clock;

	public ProfilePictureUseCase(UserRepository users, ProfilePictureStorage storage,
			UserProfileAssembler assembler, Clock clock) {
		this.users = users;
		this.storage = storage;
		this.assembler = assembler;
		this.clock = clock;
	}

	@Transactional
	public UserProfile replace(UUID userId, byte[] content) {
		if (content == null || content.length == 0) {
			throw new InvalidRequestException("The file is empty");
		}
		if (content.length > MAX_SIZE_BYTES) {
			throw new InvalidRequestException("The image must be 2 MB or smaller");
		}
		ImageFormat format = ImageFormat.detect(content)
				.orElseThrow(() -> new InvalidRequestException("Only JPEG, PNG or WebP images are allowed"));
		User user = users.findById(userId).orElseThrow(UserNotFoundException::new);

		String previous = user.getProfilePicturePath();
		user.changeProfilePicture(storage.store(userId, content, format), clock.instant());
		users.save(user);
		deleteQuietly(previous);
		return assembler.toProfile(user);
	}

	@Transactional
	public void remove(UUID userId) {
		User user = users.findById(userId).orElseThrow(UserNotFoundException::new);
		String previous = user.getProfilePicturePath();
		if (previous == null) {
			return;
		}
		user.changeProfilePicture(null, clock.instant());
		users.save(user);
		deleteQuietly(previous);
	}

	/** An orphan file is harmless; it must not fail the user's request. */
	private void deleteQuietly(String path) {
		if (path == null) {
			return;
		}
		try {
			storage.delete(path);
		} catch (RuntimeException ex) {
			log.warn("Could not delete old profile picture {}", path, ex);
		}
	}

}
