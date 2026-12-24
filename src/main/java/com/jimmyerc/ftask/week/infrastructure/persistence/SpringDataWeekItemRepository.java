package com.jimmyerc.ftask.week.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataWeekItemRepository extends JpaRepository<WeekItemJpaEntity, UUID> {

	Optional<WeekItemJpaEntity> findByIdAndUserId(UUID id, UUID userId);

	List<WeekItemJpaEntity> findAllByUserIdOrderByCategoryAscPositionAscCreatedAtAsc(UUID userId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from WeekItemJpaEntity i where i.userId = :userId and i.doneAt < :limit")
	void deleteDoneBefore(@Param("userId") UUID userId, @Param("limit") Instant limit);

}
