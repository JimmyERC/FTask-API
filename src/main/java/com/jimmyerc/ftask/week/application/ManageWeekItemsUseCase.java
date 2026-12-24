package com.jimmyerc.ftask.week.application;

import com.jimmyerc.ftask.task.application.CreateWorkFromItemUseCase;
import com.jimmyerc.ftask.task.application.CreateWorkFromItemUseCase.NewTask;
import com.jimmyerc.ftask.user.domain.exception.UserNotFoundException;
import com.jimmyerc.ftask.user.domain.port.UserRepository;
import com.jimmyerc.ftask.week.domain.exception.WeekItemNotFoundException;
import com.jimmyerc.ftask.week.domain.model.Week;
import com.jimmyerc.ftask.week.domain.model.WeekCategory;
import com.jimmyerc.ftask.week.domain.model.WeekItem;
import com.jimmyerc.ftask.week.domain.port.WeekItemRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The to-dos of the current week, and the previous one as it ended. */
@Service
public class ManageWeekItemsUseCase {

	private final WeekItemRepository items;
	private final UserRepository users;
	private final CreateWorkFromItemUseCase work;
	private final Clock clock;

	public ManageWeekItemsUseCase(WeekItemRepository items, UserRepository users, CreateWorkFromItemUseCase work,
			Clock clock) {
		this.items = items;
		this.users = users;
		this.work = work;
		this.clock = clock;
	}

	/**
	 * Also deletes what was done before the previous week. It happens here and not in a scheduled
	 * job because the server may be asleep on Sunday at midnight.
	 */
	@Transactional
	public WeekView view(UUID userId, boolean previous) {
		items.syncLinkedItems(userId);
		Week current = currentWeek(userId);
		items.deleteDoneBefore(userId, current.previous().start());
		Week week = previous ? current.previous() : current;
		return new WeekView(week, items.findAllByUserId(userId).stream().filter(week::includes).toList());
	}

	/** The new item goes to the end of its category. */
	@Transactional
	public WeekItem create(UUID userId, String title, LocalDate date, WeekCategory category) {
		int position = items.findAllByUserId(userId).stream()
				.filter(item -> item.getCategory() == category)
				.mapToInt(item -> item.getPosition() + 1)
				.max().orElse(0);
		return items.save(WeekItem.create(userId, title, date, category, position, clock.instant()));
	}

	/** Partial update: null fields do not change, and an empty date removes it. */
	@Transactional
	public WeekItem update(UUID userId, UUID itemId, Changes changes) {
		WeekItem item = find(userId, itemId);
		if (changes.title() != null) {
			item.rename(changes.title());
		}
		if (changes.date() != null) {
			item.schedule(changes.date().orElse(null));
		}
		if (changes.done() != null) {
			item.mark(changes.done(), clock.instant());
		}
		WeekCategory category = changes.category() == null ? item.getCategory() : changes.category();
		if (changes.position() != null || category != item.getCategory()) {
			move(item, category, changes.position());
		}
		return items.save(item);
	}

	/** Creates a task, in one of the user's projects or in none; the item stays and follows it. */
	@Transactional
	public WeekItem convertToTask(UUID userId, UUID itemId, UUID projectId, NewTask task) {
		WeekItem item = find(userId, itemId);
		item.requireConvertible();
		item.followTask(work.createTask(userId, item.getTitle(), task, projectId));
		return items.save(item);
	}

	/** Creates a project with its first tasks; the item stays and follows it. */
	@Transactional
	public WeekItem convertToProject(UUID userId, UUID itemId, String name, List<NewTask> firstTasks) {
		WeekItem item = find(userId, itemId);
		item.requireConvertible();
		item.followProject(work.createProject(userId, item.getTitle(), name, firstTasks));
		return items.save(item);
	}

	/** Never deletes the project or task it was converted into. */
	@Transactional
	public void delete(UUID userId, UUID itemId) {
		items.delete(find(userId, itemId).getId());
	}

	/** Renumbers the category; a null position, or one past the end, means last. */
	private void move(WeekItem item, WeekCategory category, Integer position) {
		Week week = currentWeek(item.getUserId());
		List<WeekItem> siblings = new ArrayList<>(items.findAllByUserId(item.getUserId()).stream()
				.filter(other -> other.getCategory() == category && !other.getId().equals(item.getId()))
				.filter(week::includes)
				.toList());
		siblings.add(position == null ? siblings.size() : Math.min(position, siblings.size()), item);
		for (int i = 0; i < siblings.size(); i++) {
			siblings.get(i).moveTo(category, i);
		}
		items.saveAll(siblings);
	}

	private WeekItem find(UUID userId, UUID itemId) {
		items.syncLinkedItems(userId);
		return items.findByIdAndUserId(itemId, userId).orElseThrow(WeekItemNotFoundException::new);
	}

	private Week currentWeek(UUID userId) {
		return Week.at(clock.instant(), users.findById(userId).orElseThrow(UserNotFoundException::new).getTimezone());
	}

	public record WeekView(Week week, List<WeekItem> items) {
	}

	/** @param date null: no change; empty: remove it */
	public record Changes(String title, Optional<LocalDate> date, WeekCategory category, Integer position,
			Boolean done) {
	}

}
