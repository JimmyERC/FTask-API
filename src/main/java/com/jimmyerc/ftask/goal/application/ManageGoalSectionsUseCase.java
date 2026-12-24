package com.jimmyerc.ftask.goal.application;

import com.jimmyerc.ftask.goal.domain.exception.GoalListNotFoundException;
import com.jimmyerc.ftask.goal.domain.exception.GoalSectionNotFoundException;
import com.jimmyerc.ftask.goal.domain.model.GoalList;
import com.jimmyerc.ftask.goal.domain.model.GoalSection;
import com.jimmyerc.ftask.goal.domain.port.GoalRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Only in lists that are still open. */
@Service
public class ManageGoalSectionsUseCase {

	private final GoalRepository goals;
	private final GoalCalendar calendar;
	private final Clock clock;

	public ManageGoalSectionsUseCase(GoalRepository goals, GoalCalendar calendar, Clock clock) {
		this.goals = goals;
		this.calendar = calendar;
		this.clock = clock;
	}

	/** Goes last. With {@code parentId}, it is a subsection of that section, which must be in the same list. */
	@Transactional
	public GoalSection create(UUID userId, int year, UUID parentId, String name, String icon) {
		GoalList list = goals.findList(userId, year).orElseThrow(GoalListNotFoundException::new);
		list.requireOpen(calendar.currentYear(userId));
		int position = siblings(list.id(), parentId).stream()
				.mapToInt(section -> section.getPosition() + 1)
				.max().orElse(0);
		GoalSection section;
		if (parentId == null) {
			section = GoalSection.create(list, name, icon, position, clock.instant());
		} else {
			GoalSection parent = find(userId, parentId);
			if (!parent.getListId().equals(list.id())) {
				throw new GoalSectionNotFoundException();
			}
			section = parent.createSubsection(name, icon, position, clock.instant());
		}
		goals.saveSections(List.of(section));
		return section;
	}

	/** Partial update: null fields do not change. The position is among the sections of its same level. */
	@Transactional
	public GoalSection update(UUID userId, UUID sectionId, String name, String icon, Integer position) {
		GoalSection section = findOpen(userId, sectionId);
		if (name != null) {
			section.rename(name);
		}
		if (icon != null) {
			section.changeIcon(icon);
		}
		List<GoalSection> changed = new ArrayList<>();
		if (position != null) {
			changed.addAll(siblings(section.getListId(), section.getParentId()));
			changed.removeIf(other -> other.getId().equals(sectionId));
			changed.add(Math.min(position, changed.size()), section);
			for (int i = 0; i < changed.size(); i++) {
				changed.get(i).moveTo(i);
			}
		} else {
			changed.add(section);
		}
		goals.saveSections(changed);
		return section;
	}

	@Transactional
	public void delete(UUID userId, UUID sectionId) {
		goals.deleteSection(findOpen(userId, sectionId).getId());
	}

	private List<GoalSection> siblings(UUID listId, UUID parentId) {
		return goals.findSections(listId).stream()
				.filter(section -> Objects.equals(section.getParentId(), parentId))
				.toList();
	}

	private GoalSection findOpen(UUID userId, UUID sectionId) {
		GoalSection section = find(userId, sectionId);
		goals.findList(section.getListId()).orElseThrow(GoalListNotFoundException::new)
				.requireOpen(calendar.currentYear(userId));
		return section;
	}

	private GoalSection find(UUID userId, UUID sectionId) {
		return goals.findSection(userId, sectionId).orElseThrow(GoalSectionNotFoundException::new);
	}

}
