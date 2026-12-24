package com.jimmyerc.ftask.goal.application;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import com.jimmyerc.ftask.goal.domain.exception.GoalListNotFoundException;
import com.jimmyerc.ftask.goal.domain.model.GoalItem;
import com.jimmyerc.ftask.goal.domain.model.GoalList;
import com.jimmyerc.ftask.goal.domain.model.GoalProgress;
import com.jimmyerc.ftask.goal.domain.model.GoalSection;
import com.jimmyerc.ftask.goal.domain.port.GoalRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One list per year. Lists of past years are read-only history. */
@Service
public class ManageGoalListsUseCase {

	private final GoalRepository goals;
	private final GoalCalendar calendar;
	private final Clock clock;

	public ManageGoalListsUseCase(GoalRepository goals, GoalCalendar calendar, Clock clock) {
		this.goals = goals;
		this.calendar = calendar;
		this.clock = clock;
	}

	/** Starts with the recurring items of the latest earlier list, in the same sections. */
	@Transactional
	public GoalListView create(UUID userId, int year) {
		if (year < calendar.currentYear(userId)) {
			throw new InvalidRequestException(year + " already ended");
		}
		if (goals.findList(userId, year).isPresent()) {
			throw new ConflictException("You already have a list for " + year);
		}
		GoalList list = goals.saveList(GoalList.create(userId, year, clock.instant()));
		goals.findLatestListBefore(userId, year).ifPresent(source -> copyRecurring(source, list));
		return view(list);
	}

	@Transactional
	public List<GoalYearView> list(UUID userId) {
		calendar.syncLinkedItems(userId);
		int currentYear = calendar.currentYear(userId);
		return goals.findProgress(userId).stream()
				.map(progress -> new GoalYearView(progress, progress.year() < currentYear))
				.toList();
	}

	@Transactional
	public GoalListView get(UUID userId, int year) {
		calendar.syncLinkedItems(userId);
		return view(find(userId, year));
	}

	@Transactional
	public void delete(UUID userId, int year) {
		GoalList list = find(userId, year);
		list.requireOpen(calendar.currentYear(userId));
		goals.deleteList(list.id());
	}

	private void copyRecurring(GoalList source, GoalList target) {
		Instant now = clock.instant();
		List<GoalSection> sections = goals.findSections(source.id());
		List<GoalItem> recurring = goals.findItemsOfList(source.id()).stream().filter(GoalItem::isRecurring).toList();

		// A subsection with recurring items brings its section too.
		Set<UUID> needed = new HashSet<>();
		recurring.forEach(item -> needed.add(item.getSectionId()));
		sections.stream()
				.filter(section -> section.getParentId() != null && needed.contains(section.getId()))
				.forEach(section -> needed.add(section.getParentId()));

		Map<UUID, UUID> copies = new HashMap<>();
		copySections(sections.stream().filter(section -> section.getParentId() == null).toList(), needed, target,
				copies, now);
		copySections(sections.stream().filter(section -> section.getParentId() != null).toList(), needed, target,
				copies, now);
		goals.saveItems(recurring.stream()
				.map(item -> item.repeatIn(copies.get(item.getSectionId()), target.year() - source.year(), now))
				.toList());
	}

	private void copySections(List<GoalSection> sections, Set<UUID> needed, GoalList target, Map<UUID, UUID> copies,
			Instant now) {
		goals.saveSections(sections.stream()
				.filter(section -> needed.contains(section.getId()))
				.map(section -> {
					GoalSection copy = section.copyTo(target, copies.get(section.getParentId()), now);
					copies.put(section.getId(), copy.getId());
					return copy;
				})
				.toList());
	}

	private GoalListView view(GoalList list) {
		return new GoalListView(list, list.isClosed(calendar.currentYear(list.userId())), goals.findSections(list.id()),
				goals.findItemsOfList(list.id()));
	}

	private GoalList find(UUID userId, int year) {
		return goals.findList(userId, year).orElseThrow(GoalListNotFoundException::new);
	}

	/** Sections (with subsections) and items, each sorted by position. */
	public record GoalListView(GoalList list, boolean closed, List<GoalSection> sections, List<GoalItem> items) {
	}

	public record GoalYearView(GoalProgress progress, boolean closed) {
	}

}
