package com.jimmyerc.ftask.auth.domain.port;

import com.jimmyerc.ftask.auth.domain.model.RefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface RefreshTokenRepository {

	RefreshToken save(RefreshToken token);

	Optional<RefreshToken> findByTokenHash(String tokenHash);

	void revokeAllForUser(UUID userId, Instant now);

}
