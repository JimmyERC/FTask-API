package com.jimmyerc.ftask.goal.application;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import com.jimmyerc.ftask.goal.domain.exception.GoalItemNotFoundException;
import com.jimmyerc.ftask.goal.domain.exception.GoalListNotFoundException;
import com.jimmyerc.ftask.goal.domain.exception.GoalSectionNotFoundException;
import com.jimmyerc.ftask.goal.domain.model.GoalItem;
import com.jimmyerc.ftask.goal.domain.model.GoalSection;
import com.jimmyerc.ftask.goal.domain.port.GoalRepository;
import com.jimmyerc.ftask.task.application.CreateWorkFromItemUseCase;
import com.jimmyerc.ftask.task.application.CreateWorkFromItemUseCase.NewTask;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Only in lists that are still open. */
@Service
public class ManageGoalItemsUseCase {

	private final GoalRepository goals;
	private final CreateWorkFromItemUseCase work;
	private final GoalCalendar calendar;
	private final Clock clock;

	public ManageGoalItemsUseCase(GoalRepository goals, CreateWorkFromItemUseCase work, GoalCalendar calendar,
			Clock clock) {
		this.goals = goals;
		this.work = work;
		this.calendar = calendar;
		this.clock = clock;
	}

	/** The new item goes to the end of its section. */
	@Transactional
	public GoalItem create(UUID userId, UUID sectionId, String title, LocalDate date, boolean recurring) {
		GoalSection section = findSection(userId, sectionId);
		requireOpen(section);
		int position = goals.findItems(sectionId).stream()
				.mapToInt(item -> item.getPosition() + 1)
				.max().orElse(0);
		GoalItem item = GoalItem.create(section, title, date, recurring, position, clock.instant());
		goals.saveItems(List.of(item));
		return item;
	}

	/** Partial update: null fields do not change, and an empty date removes it. */
	@Transactional
	public GoalItem update(UUID userId, UUID itemId, Changes changes) {
		GoalItem item = find(userId, itemId);
		if (changes.title() != null) {
			item.rename(changes.title());
		}
		if (changes.date() != null) {
			item.schedule(changes.date().orElse(null));
		}
		if (changes.recurring() != null) {
			item.repeatEveryYear(changes.recurring());
		}
		if (changes.done() != null) {
			item.mark(changes.done(), clock.instant());
		}
		UUID sectionId = changes.sectionId() == null ? item.getSectionId() : changes.sectionId();
		if (changes.position() != null || !sectionId.equals(item.getSectionId())) {
			move(item, sectionId, changes.position());
		} else {
			goals.saveItems(List.of(item));
		}
		return item;
	}

	/** Creates a task, in one of the user's projects or in none; the item stays and follows it. */
	@Transactional
	public GoalItem convertToTask(UUID userId, UUID itemId, UUID projectId, NewTask task) {
		GoalItem item = find(userId, itemId);
		item.requireConvertible();
		item.followTask(work.createTask(userId, item.getTitle(), task, projectId));
		goals.saveItems(List.of(item));
		return item;
	}

	/** Creates a project with its first tasks; the item stays and follows it. */
	@Transactional
	public GoalItem convertToProject(UUID userId, UUID itemId, String name, List<NewTask> firstTasks) {
		GoalItem item = find(userId, itemId);
		item.requireConvertible();
		item.followProject(work.createProject(userId, item.getTitle(), name, firstTasks));
		goals.saveItems(List.of(item));
		return item;
	}

	/** Never deletes the project or task it was converted into. */
	@Transactional
	public void delete(UUID userId, UUID itemId) {
		goals.deleteItem(find(userId, itemId).getId());
	}

	/** Renumbers the section; a null position, or one past the end, means last. */
	private void move(GoalItem item, UUID sectionId, Integer position) {
		if (!sectionId.equals(item.getSectionId())) {
			UUID target = findSection(item.getUserId(), sectionId).getListId();
			if (!target.equals(findSection(item.getUserId(), item.getSectionId()).getListId())) {
				throw new InvalidRequestException("An item can only move to a section of the same year");
			}
		}
		List<GoalItem> siblings = new ArrayList<>(goals.findItems(sectionId));
		siblings.removeIf(other -> other.getId().equals(item.getId()));
		siblings.add(position == null ? siblings.size() : Math.min(position, siblings.size()), item);
		for (int i = 0; i < siblings.size(); i++) {
			siblings.get(i).moveTo(sectionId, i);
		}
		goals.saveItems(siblings);
	}

	private GoalSection findSection(UUID userId, UUID sectionId) {
		return goals.findSection(userId, sectionId).orElseThrow(GoalSectionNotFoundException::new);
	}

	private GoalItem find(UUID userId, UUID itemId) {
		calendar.syncLinkedItems(userId);
		GoalItem item = goals.findItem(userId, itemId).orElseThrow(GoalItemNotFoundException::new);
		requireOpen(findSection(userId, item.getSectionId()));
		return item;
	}

	private void requireOpen(GoalSection section) {
		goals.findList(section.getListId()).orElseThrow(GoalListNotFoundException::new)
				.requireOpen(calendar.currentYear(section.getUserId()));
	}

	/** @param date null: no change; empty: remove it */
	public record Changes(String title, Optional<LocalDate> date, Boolean recurring, UUID sectionId,
			Integer position, Boolean done) {
	}

}
