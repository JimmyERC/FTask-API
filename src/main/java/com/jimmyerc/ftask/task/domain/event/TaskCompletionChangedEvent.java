package com.jimmyerc.ftask.task.domain.event;

import java.util.UUID;

/** Published when one or more tasks of the user were completed or reopened. */
public record TaskCompletionChangedEvent(UUID userId) {
}
