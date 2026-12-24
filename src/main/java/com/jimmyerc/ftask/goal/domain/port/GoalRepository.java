package com.jimmyerc.ftask.goal.domain.port;

import com.jimmyerc.ftask.goal.domain.model.GoalItem;
import com.jimmyerc.ftask.goal.domain.model.GoalList;
import com.jimmyerc.ftask.goal.domain.model.GoalProgress;
import com.jimmyerc.ftask.goal.domain.model.GoalSection;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Lists with their sections and items. Deleting something deletes what it contains. */
public interface GoalRepository {

	GoalList saveList(GoalList list);

	Optional<GoalList> findList(UUID userId, int year);

	Optional<GoalList> findList(UUID listId);

	/** The most recent list of a year before {@code year}. */
	Optional<GoalList> findLatestListBefore(UUID userId, int year);

	/** Every list of the user, latest year first. */
	List<GoalProgress> findProgress(UUID userId);

	void deleteList(UUID listId);

	void saveSections(Collection<GoalSection> sections);

	Optional<GoalSection> findSection(UUID userId, UUID sectionId);

	/** Sections and subsections, by position. */
	List<GoalSection> findSections(UUID listId);

	void deleteSection(UUID sectionId);

	void saveItems(Collection<GoalItem> items);

	Optional<GoalItem> findItem(UUID userId, UUID itemId);

	/** By position. */
	List<GoalItem> findItems(UUID sectionId);

	/** Items of every section of the list, by position. */
	List<GoalItem> findItemsOfList(UUID listId);

	void deleteItem(UUID itemId);

	/**
	 * Brings the converted items of the user up to date: done when their project or task is completed,
	 * and plain items again if it was deleted. In the years before {@code currentYear} what was done
	 * does not change any more.
	 */
	void syncLinkedItems(UUID userId, int currentYear);

}
