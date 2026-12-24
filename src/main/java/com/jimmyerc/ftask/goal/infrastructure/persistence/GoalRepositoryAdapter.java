package com.jimmyerc.ftask.goal.infrastructure.persistence;

import com.jimmyerc.ftask.goal.domain.model.GoalItem;
import com.jimmyerc.ftask.goal.domain.model.GoalList;
import com.jimmyerc.ftask.goal.domain.model.GoalProgress;
import com.jimmyerc.ftask.goal.domain.model.GoalSection;
import com.jimmyerc.ftask.goal.domain.port.GoalRepository;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Deletions cascade in the database. */
@Repository
class GoalRepositoryAdapter implements GoalRepository {

	private final SpringDataGoalListRepository lists;
	private final SpringDataGoalSectionRepository sections;
	private final SpringDataGoalItemRepository items;

	GoalRepositoryAdapter(SpringDataGoalListRepository lists, SpringDataGoalSectionRepository sections,
			SpringDataGoalItemRepository items) {
		this.lists = lists;
		this.sections = sections;
		this.items = items;
	}

	@Override
	public GoalList saveList(GoalList list) {
		lists.save(new GoalListJpaEntity(list.id(), list.userId(), list.year(), list.createdAt()));
		return list;
	}

	@Override
	public Optional<GoalList> findList(UUID userId, int year) {
		return lists.findByUserIdAndYear(userId, year).map(GoalRepositoryAdapter::toDomain);
	}

	@Override
	public Optional<GoalList> findList(UUID listId) {
		return lists.findById(listId).map(GoalRepositoryAdapter::toDomain);
	}

	@Override
	public Optional<GoalList> findLatestListBefore(UUID userId, int year) {
		return lists.findFirstByUserIdAndYearLessThanOrderByYearDesc(userId, year)
				.map(GoalRepositoryAdapter::toDomain);
	}

	@Override
	public List<GoalProgress> findProgress(UUID userId) {
		return lists.findProgress(userId);
	}

	@Override
	public void deleteList(UUID listId) {
		lists.deleteById(listId);
	}

	@Override
	public void saveSections(Collection<GoalSection> changed) {
		sections.saveAll(changed.stream().map(section -> new GoalSectionJpaEntity(section.getId(),
				section.getListId(), section.getUserId(), section.getParentId(), section.getName(),
				section.getIcon(), section.getPosition(), section.getCreatedAt())).toList());
	}

	@Override
	public Optional<GoalSection> findSection(UUID userId, UUID sectionId) {
		return sections.findByIdAndUserId(sectionId, userId).map(GoalRepositoryAdapter::toDomain);
	}

	@Override
	public List<GoalSection> findSections(UUID listId) {
		return sections.findAllByListIdOrderByPositionAscCreatedAtAsc(listId).stream()
				.map(GoalRepositoryAdapter::toDomain).toList();
	}

	@Override
	public void deleteSection(UUID sectionId) {
		sections.deleteById(sectionId);
	}

	@Override
	public void saveItems(Collection<GoalItem> changed) {
		items.saveAll(changed.stream().map(item -> new GoalItemJpaEntity(item.getId(), item.getSectionId(),
				item.getUserId(), item.getTitle(), item.getDate(), item.isRecurring(), item.getPosition(),
				item.getCreatedAt(), item.getDoneAt(), item.getProjectId(), item.getTaskId())).toList());
	}

	@Override
	public Optional<GoalItem> findItem(UUID userId, UUID itemId) {
		return items.findByIdAndUserId(itemId, userId).map(GoalRepositoryAdapter::toDomain);
	}

	@Override
	public List<GoalItem> findItems(UUID sectionId) {
		return items.findAllBySectionIdOrderByPositionAscCreatedAtAsc(sectionId).stream()
				.map(GoalRepositoryAdapter::toDomain).toList();
	}

	@Override
	public List<GoalItem> findItemsOfList(UUID listId) {
		return items.findAllByListId(listId).stream().map(GoalRepositoryAdapter::toDomain).toList();
	}

	@Override
	public void deleteItem(UUID itemId) {
		items.deleteById(itemId);
	}

	@Override
	public void syncLinkedItems(UUID userId, int currentYear) {
		items.syncWithProjects(userId, currentYear);
		items.syncWithTasks(userId, currentYear);
	}

	private static GoalList toDomain(GoalListJpaEntity entity) {
		return new GoalList(entity.getId(), entity.getUserId(), entity.getYear(), entity.getCreatedAt());
	}

	private static GoalSection toDomain(GoalSectionJpaEntity entity) {
		return GoalSection.restore(entity.getId(), entity.getListId(), entity.getUserId(), entity.getParentId(),
				entity.getName(), entity.getIcon(), entity.getPosition(), entity.getCreatedAt());
	}

	private static GoalItem toDomain(GoalItemJpaEntity entity) {
		return GoalItem.restore(entity.getId(), entity.getSectionId(), entity.getUserId(), entity.getTitle(),
				entity.getDate(), entity.isRecurring(), entity.getPosition(), entity.getCreatedAt(),
				entity.getDoneAt(), entity.getProjectId(), entity.getTaskId());
	}

}
