package com.jimmyerc.ftask.project.domain.event;

import java.util.UUID;

/** Published inside the deletion transaction; the task module hides the project's tasks. */
public record ProjectDeletedEvent(UUID projectId) {
}
