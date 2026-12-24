package com.jimmyerc.ftask.week.domain.port;

import com.jimmyerc.ftask.week.domain.model.WeekItem;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WeekItemRepository {

	WeekItem save(WeekItem item);

	void saveAll(Collection<WeekItem> items);

	Optional<WeekItem> findByIdAndUserId(UUID id, UUID userId);

	/** Sorted by category and position. */
	List<WeekItem> findAllByUserId(UUID userId);

	void delete(UUID id);

	void deleteDoneBefore(UUID userId, Instant limit);

	/**
	 * Brings the converted items of the user up to date: done when their project or task is completed,
	 * and plain items again if it was deleted.
	 */
	void syncLinkedItems(UUID userId);

}
