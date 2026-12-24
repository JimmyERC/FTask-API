package com.jimmyerc.ftask.goal.domain.model;

/** {@code total} is the first X of "X things I want to do in X year". */
public record GoalProgress(int year, int total, int done) {
}
