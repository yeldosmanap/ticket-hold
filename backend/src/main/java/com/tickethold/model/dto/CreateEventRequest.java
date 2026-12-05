package com.tickethold.model.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Мероприятие и схема зала: rows × seatsPerRow, ряды делятся на ценовые категории.
 * TODO: проверить, что диапазоны категорий не пересекаются и покрывают все ряды.
 */
public record CreateEventRequest(
        @NotBlank String name,
        @NotNull @Future OffsetDateTime date,
        @Min(1) int rows,
        @Min(1) int seatsPerRow,
        @NotEmpty List<@Valid SeatCategory> categories
) {

    public record SeatCategory(
            @NotBlank String name,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @Min(1) int fromRow,
            @Min(1) int toRow
    ) {
    }
}
