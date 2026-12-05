package com.tickethold.model.dto;

import com.tickethold.model.entity.EventStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record EventResponse(
        UUID id,
        String name,
        OffsetDateTime date,
        EventStatus status
) {
}
