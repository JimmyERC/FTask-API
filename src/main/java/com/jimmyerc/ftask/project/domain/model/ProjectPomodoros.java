package com.jimmyerc.ftask.project.domain.model;

/** A project has no estimate of its own: both numbers are the sum of its tasks. */
public record ProjectPomodoros(int estimated, int completed) {

	public static final ProjectPomodoros NONE = new ProjectPomodoros(0, 0);

}
