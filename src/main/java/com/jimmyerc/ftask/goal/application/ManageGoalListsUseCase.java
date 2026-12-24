package com.jimmyerc.ftask.goal.application;

import com.jimmyerc.ftask.shared.domain.exception.ConflictException;
import com.jimmyerc.ftask.goal.domain.exception.GoalListNotFoundException;
import com.jimmyerc.ftask.goal.domain.model.GoalItem;
import com.jimmyerc.ftask.goal.domain.model.GoalList;
import com.jimmyerc.ftask.goal.domain.model.GoalProgress;
import com.jimmyerc.ftask.goal.domain.model.GoalSection;
import com.jimmyerc.ftask.goal.domain.port.GoalRepository;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** One list per year. */
@Service
public class ManageGoalListsUseCase {

	private final GoalRepository goals;
	private final Clock clock;

	public ManageGoalListsUseCase(GoalRepository goals, Clock clock) {
		this.goals = goals;
		this.clock = clock;
	}

	@Transactional
	public GoalListView create(UUID userId, int year) {
		if (goals.findList(userId, year).isPresent()) {
			throw new ConflictException("You already have a list for " + year);
		}
		return view(goals.saveList(GoalList.create(userId, year, clock.instant())));
	}

	@Transactional(readOnly = true)
	public List<GoalProgress> list(UUID userId) {
		return goals.findProgress(userId);
	}

	@Transactional(readOnly = true)
	public GoalListView get(UUID userId, int year) {
		return view(find(userId, year));
	}

	@Transactional
	public void delete(UUID userId, int year) {
		goals.deleteList(find(userId, year).id());
	}

	private GoalListView view(GoalList list) {
		return new GoalListView(list, goals.findSections(list.id()), goals.findItemsOfList(list.id()));
	}

	private GoalList find(UUID userId, int year) {
		return goals.findList(userId, year).orElseThrow(GoalListNotFoundException::new);
	}

	/** Sections (with subsections) and items, each sorted by position. */
	public record GoalListView(GoalList list, List<GoalSection> sections, List<GoalItem> items) {
	}

}
