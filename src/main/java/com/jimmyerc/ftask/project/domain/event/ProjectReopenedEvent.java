package com.jimmyerc.ftask.project.domain.event;

import java.util.UUID;

/** Published when a project is reopened; the task module restores the tasks it had completed. */
public record ProjectReopenedEvent(UUID projectId, UUID userId) {
}
