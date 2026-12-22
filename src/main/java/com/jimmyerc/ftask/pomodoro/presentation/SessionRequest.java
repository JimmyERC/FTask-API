package com.jimmyerc.ftask.pomodoro.presentation;

import com.jimmyerc.ftask.pomodoro.domain.model.SessionStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/** ISO-8601 instants, e.g. {@code 2026-12-21T18:00:00Z} or {@code 2026-12-21T12:00:00-06:00}. */
public record SessionRequest(@NotNull Instant startedAt, @NotNull Instant endedAt, @NotNull SessionStatus status) {
}
