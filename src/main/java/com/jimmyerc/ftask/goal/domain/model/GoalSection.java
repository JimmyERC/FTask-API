package com.jimmyerc.ftask.goal.domain.model;

import com.jimmyerc.ftask.shared.domain.exception.InvalidRequestException;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import lombok.Getter;

/** A group of items, e.g. "Books". It may have subsections, but only one level. */
@Getter
public class GoalSection {

	private final UUID id;
	private final UUID listId;
	private final UUID userId;
	private final UUID parentId;
	private String name;
	private String icon;
	private int position;
	private final Instant createdAt;

	private GoalSection(UUID id, UUID listId, UUID userId, UUID parentId, String name, String icon, int position,
			Instant createdAt) {
		this.id = Objects.requireNonNull(id);
		this.listId = Objects.requireNonNull(listId);
		this.userId = Objects.requireNonNull(userId);
		this.parentId = parentId;
		this.name = Objects.requireNonNull(name);
		this.icon = icon;
		this.position = position;
		this.createdAt = Objects.requireNonNull(createdAt);
	}

	public static GoalSection create(GoalList list, String name, String icon, int position, Instant now) {
		return new GoalSection(UUID.randomUUID(), list.id(), list.userId(), null, name.trim(), blankToNull(icon),
				position, now);
	}

	public GoalSection createSubsection(String name, String icon, int position, Instant now) {
		if (parentId != null) {
			throw new InvalidRequestException("A subsection cannot have subsections");
		}
		return new GoalSection(UUID.randomUUID(), listId, userId, id, name.trim(), blankToNull(icon), position, now);
	}

	/** The same section in another list. {@code parentId} is the copy of its parent, if it has one. */
	public GoalSection copyTo(GoalList list, UUID parentId, Instant now) {
		return new GoalSection(UUID.randomUUID(), list.id(), userId, parentId, name, icon, position, now);
	}

	public static GoalSection restore(UUID id, UUID listId, UUID userId, UUID parentId, String name, String icon,
			int position, Instant createdAt) {
		return new GoalSection(id, listId, userId, parentId, name, icon, position, createdAt);
	}

	public void rename(String name) {
		this.name = name.trim();
	}

	/** A blank icon removes it. */
	public void changeIcon(String icon) {
		this.icon = blankToNull(icon);
	}

	public void moveTo(int position) {
		this.position = position;
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

}
