package com.jimmyerc.ftask.auth.infrastructure.persistence;

import com.jimmyerc.ftask.auth.domain.model.OtpPurpose;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataOtpCodeRepository extends JpaRepository<OtpCodeJpaEntity, UUID> {

	Optional<OtpCodeJpaEntity> findFirstByUserIdAndPurposeOrderByCreatedAtDesc(UUID userId, OtpPurpose purpose);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("update OtpCodeJpaEntity o set o.used = true "
			+ "where o.userId = :userId and o.purpose = :purpose and o.used = false")
	void invalidateAll(@Param("userId") UUID userId, @Param("purpose") OtpPurpose purpose);

}
