package com.jimmyerc.ftask.user.domain.event;

import java.util.UUID;

public record PasswordChangedEvent(UUID userId) {
}
