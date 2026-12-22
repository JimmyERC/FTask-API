package com.jimmyerc.ftask.support;

import com.jimmyerc.ftask.user.domain.model.ImageFormat;
import com.jimmyerc.ftask.user.domain.port.ProfilePictureStorage;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryProfilePictureStorage implements ProfilePictureStorage {

	private final Map<String, byte[]> files = new ConcurrentHashMap<>();

	@Override
	public String store(UUID userId, byte[] content, ImageFormat format) {
		String path = userId + "/" + UUID.randomUUID() + "." + format.extension();
		files.put(path, content);
		return path;
	}

	@Override
	public void delete(String path) {
		files.remove(path);
	}

	@Override
	public String publicUrl(String path) {
		return "http://storage.test/" + path;
	}

	public Set<String> paths() {
		return files.keySet();
	}

	public void clear() {
		files.clear();
	}

}
