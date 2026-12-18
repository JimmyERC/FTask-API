package com.jimmyerc.ftask.auth.infrastructure.persistence;

import com.jimmyerc.ftask.auth.domain.model.RefreshToken;
import com.jimmyerc.ftask.auth.domain.port.RefreshTokenRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class RefreshTokenRepositoryAdapter implements RefreshTokenRepository {

	private final SpringDataRefreshTokenRepository jpa;

	RefreshTokenRepositoryAdapter(SpringDataRefreshTokenRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public RefreshToken save(RefreshToken token) {
		return toDomain(jpa.save(new RefreshTokenJpaEntity(token.getId(), token.getUserId(), token.getTokenHash(),
				token.getExpiresAt(), token.getRevokedAt(), token.getCreatedAt())));
	}

	@Override
	public Optional<RefreshToken> findByTokenHash(String tokenHash) {
		return jpa.findByTokenHash(tokenHash).map(RefreshTokenRepositoryAdapter::toDomain);
	}

	@Override
	public void revokeAllForUser(UUID userId, Instant now) {
		jpa.revokeAllForUser(userId, now);
	}

	private static RefreshToken toDomain(RefreshTokenJpaEntity entity) {
		return RefreshToken.restore(entity.getId(), entity.getUserId(), entity.getTokenHash(), entity.getExpiresAt(),
				entity.getRevokedAt(), entity.getCreatedAt());
	}

}
