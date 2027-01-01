package com.jimmyerc.ftask.pomodoro.presentation;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** {@code startedAt} is when the user started it: the pauses are not taken out. */
public record CompletedPomodoroRequest(@NotNull Instant startedAt, @NotNull Instant endedAt) {
}
