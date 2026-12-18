package com.jimmyerc.ftask.auth.infrastructure.persistence;

import com.jimmyerc.ftask.auth.domain.model.OtpCode;
import com.jimmyerc.ftask.auth.domain.model.OtpPurpose;
import com.jimmyerc.ftask.auth.domain.port.OtpCodeRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class OtpCodeRepositoryAdapter implements OtpCodeRepository {

	private final SpringDataOtpCodeRepository jpa;

	OtpCodeRepositoryAdapter(SpringDataOtpCodeRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public OtpCode save(OtpCode code) {
		return toDomain(jpa.save(new OtpCodeJpaEntity(code.getId(), code.getUserId(), code.getPurpose(),
				code.getCodeHash(), code.getExpiresAt(), code.getAttempts(), code.isUsed(), code.getCreatedAt())));
	}

	@Override
	public Optional<OtpCode> findLatest(UUID userId, OtpPurpose purpose) {
		return jpa.findFirstByUserIdAndPurposeOrderByCreatedAtDesc(userId, purpose)
				.map(OtpCodeRepositoryAdapter::toDomain);
	}

	@Override
	public void invalidateAll(UUID userId, OtpPurpose purpose) {
		jpa.invalidateAll(userId, purpose);
	}

	private static OtpCode toDomain(OtpCodeJpaEntity entity) {
		return OtpCode.restore(entity.getId(), entity.getUserId(), entity.getPurpose(), entity.getCodeHash(),
				entity.getExpiresAt(), entity.getAttempts(), entity.isUsed(), entity.getCreatedAt());
	}

}
