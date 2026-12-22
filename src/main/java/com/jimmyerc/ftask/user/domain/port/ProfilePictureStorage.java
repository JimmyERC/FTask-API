package com.jimmyerc.ftask.user.domain.port;

import com.jimmyerc.ftask.user.domain.model.ImageFormat;
import java.util.UUID;

public interface ProfilePictureStorage {

	/** Stores the image and returns its path inside the storage. */
	String store(UUID userId, byte[] content, ImageFormat format);

	void delete(String path);

	String publicUrl(String path);

}
