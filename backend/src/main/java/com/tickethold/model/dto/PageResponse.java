package com.tickethold.model.dto;

import java.util.List;

/** Стабильный формат страницы вместо сериализации Spring Data {@code Page} напрямую. */
public record PageResponse<T>(
        List<T> content,
        int number,
        int size,
        long totalElements,
        int totalPages
) {
}
