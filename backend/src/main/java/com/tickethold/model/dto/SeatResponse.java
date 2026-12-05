package com.tickethold.model.dto;

import com.tickethold.model.entity.SeatStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record SeatResponse(
        UUID id,
        int row,
        int number,
        String category,
        BigDecimal price,
        SeatStatus status
) {
}
