package com.tickethold.model.dto;

import com.tickethold.model.entity.ReservationStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ReservationResponse(
        UUID id,
        UUID eventId,
        String eventName,
        List<SeatResponse> seats,
        ReservationStatus status,
        Instant expiresAt,
        BigDecimal totalAmount,
        Instant createdAt
) {
}
