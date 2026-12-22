package com.jimmyerc.ftask.auth.domain.port;

import com.jimmyerc.ftask.auth.domain.model.OtpCode;
import com.jimmyerc.ftask.auth.domain.model.OtpPurpose;
import java.util.Optional;
import java.util.UUID;

public interface OtpCodeRepository {

	OtpCode save(OtpCode code);

	/** The newest code of that purpose, used or not. */
	Optional<OtpCode> findLatest(UUID userId, OtpPurpose purpose);

	/** Marks every unused code of that purpose as used. */
	void invalidateAll(UUID userId, OtpPurpose purpose);

}
