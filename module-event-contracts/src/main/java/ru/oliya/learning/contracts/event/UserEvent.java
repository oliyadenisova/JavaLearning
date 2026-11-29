package ru.oliya.learning.contracts.event;

import java.time.Instant;

public record UserEvent(
        UserEventType eventType,
        Long userId,
        String email,
        Instant occurredAt
) {}