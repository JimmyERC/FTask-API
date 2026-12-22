package com.jimmyerc.ftask.metrics.domain.model;

/**
 * @param completedPomodoros  completed focus sessions started in the period
 * @param focusSeconds        time of every focus session started in the period, interrupted ones included
 * @param completedTasks      tasks completed in the period that are still completed
 * @param completedProjects   projects completed in the period that are still completed
 * @param inProgressProjects  projects in progress right now (not tied to the period)
 */
public record Metrics(long completedPomodoros, long focusSeconds, long completedTasks, long completedProjects,
		long inProgressProjects) {
}
