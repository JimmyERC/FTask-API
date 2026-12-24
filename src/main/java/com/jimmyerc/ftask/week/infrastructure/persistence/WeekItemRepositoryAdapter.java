package com.jimmyerc.ftask.week.infrastructure.persistence;

import com.jimmyerc.ftask.week.domain.model.WeekItem;
import com.jimmyerc.ftask.week.domain.port.WeekItemRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
class WeekItemRepositoryAdapter implements WeekItemRepository {

	private final SpringDataWeekItemRepository jpa;

	WeekItemRepositoryAdapter(SpringDataWeekItemRepository jpa) {
		this.jpa = jpa;
	}

	@Override
	public WeekItem save(WeekItem item) {
		return toDomain(jpa.save(toEntity(item)));
	}

	@Override
	public void saveAll(Collection<WeekItem> items) {
		jpa.saveAll(items.stream().map(WeekItemRepositoryAdapter::toEntity).toList());
	}

	@Override
	public Optional<WeekItem> findByIdAndUserId(UUID id, UUID userId) {
		return jpa.findByIdAndUserId(id, userId).map(WeekItemRepositoryAdapter::toDomain);
	}

	@Override
	public List<WeekItem> findAllByUserId(UUID userId) {
		return jpa.findAllByUserIdOrderByCategoryAscPositionAscCreatedAtAsc(userId).stream()
				.map(WeekItemRepositoryAdapter::toDomain).toList();
	}

	@Override
	public void delete(UUID id) {
		jpa.deleteById(id);
	}

	@Override
	public void deleteDoneBefore(UUID userId, Instant limit) {
		jpa.deleteDoneBefore(userId, limit);
	}

	@Override
	public void syncLinkedItems(UUID userId) {
		jpa.syncWithProjects(userId);
		jpa.syncWithTasks(userId);
	}

	private static WeekItemJpaEntity toEntity(WeekItem item) {
		return new WeekItemJpaEntity(item.getId(), item.getUserId(), item.getTitle(), item.getDate(),
				item.getCategory(), item.getPosition(), item.getCreatedAt(), item.getDoneAt(),
				item.getProjectId(), item.getTaskId());
	}

	private static WeekItem toDomain(WeekItemJpaEntity entity) {
		return WeekItem.restore(entity.getId(), entity.getUserId(), entity.getTitle(), entity.getDate(),
				entity.getCategory(), entity.getPosition(), entity.getCreatedAt(), entity.getDoneAt(),
				entity.getProjectId(), entity.getTaskId());
	}

}
