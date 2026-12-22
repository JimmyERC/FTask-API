package com.jimmyerc.ftask.user.domain.event;

import java.util.UUID;

/** Published inside the registration transaction; listeners that fail roll it back. */
public record UserRegisteredEvent(UUID userId, String email, String username) {
}
