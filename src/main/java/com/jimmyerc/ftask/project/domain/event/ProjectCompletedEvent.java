package com.jimmyerc.ftask.project.domain.event;

import java.util.UUID;

/** Published when a project is completed; the task module completes its tasks. */
public record ProjectCompletedEvent(UUID projectId, UUID userId) {
}
