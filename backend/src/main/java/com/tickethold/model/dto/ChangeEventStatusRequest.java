package com.tickethold.model.dto;

import com.tickethold.model.entity.EventStatus;
import jakarta.validation.constraints.NotNull;

public record ChangeEventStatusRequest(@NotNull EventStatus status) {
}
