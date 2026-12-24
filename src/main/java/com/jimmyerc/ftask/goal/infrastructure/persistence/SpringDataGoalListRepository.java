package com.jimmyerc.ftask.goal.infrastructure.persistence;

import com.jimmyerc.ftask.goal.domain.model.GoalProgress;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface SpringDataGoalListRepository extends JpaRepository<GoalListJpaEntity, UUID> {

	Optional<GoalListJpaEntity> findByUserIdAndYear(UUID userId, int year);

	Optional<GoalListJpaEntity> findFirstByUserIdAndYearLessThanOrderByYearDesc(UUID userId, int year);

	@Query("select new com.jimmyerc.ftask.goal.domain.model.GoalProgress(l.year, "
			+ "cast(count(i.id) as integer), cast(count(i.doneAt) as integer)) from GoalListJpaEntity l "
			+ "left join GoalSectionJpaEntity s on s.listId = l.id "
			+ "left join GoalItemJpaEntity i on i.sectionId = s.id "
			+ "where l.userId = :userId group by l.year order by l.year desc")
	List<GoalProgress> findProgress(@Param("userId") UUID userId);

}
