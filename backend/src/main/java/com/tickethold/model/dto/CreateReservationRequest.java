package com.tickethold.model.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record CreateReservationRequest(
        @NotNull UUID eventId,
        @NotEmpty @Size(max = 6) List<@NotNull UUID> seatIds
) {
}
