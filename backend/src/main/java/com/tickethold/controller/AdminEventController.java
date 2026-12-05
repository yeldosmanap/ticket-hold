package com.tickethold.controller;

import com.tickethold.model.dto.ChangeEventStatusRequest;
import com.tickethold.model.dto.CreateEventRequest;
import com.tickethold.model.dto.EventResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

/** Эндпоинты администратора (роль ADMIN). */
@RestController
@RequestMapping("/api/admin/events")
@Tag(name = "Admin: Events", description = "Управление мероприятиями (роль ADMIN)")
@ApiResponse(responseCode = "401", description = "Не аутентифицирован", content = @Content)
@ApiResponse(responseCode = "403", description = "Нет роли ADMIN", content = @Content)
public class AdminEventController {

    /** POST /api/admin/events — создать мероприятие и сгенерировать места по схеме. Ответ: 201 + Location. */
    @Operation(summary = "Создать мероприятие", description = "Создаёт мероприятие в статусе DRAFT и генерирует места по схеме: ряды × места, ценовые категории по диапазонам рядов.")
    @ApiResponse(responseCode = "201", description = "Мероприятие создано",
            headers = @Header(name = "Location", description = "URI карты мест созданного мероприятия"))
    @ApiResponse(responseCode = "400", description = "Ошибка валидации (например, диапазоны категорий пересекаются)",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<EventResponse> create(@Valid @RequestBody CreateEventRequest request) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    /** PATCH /api/admin/events/{id}/status — открыть/закрыть продажи. */
    @Operation(summary = "Сменить статус продаж", description = "DRAFT → ON_SALE → CLOSED.")
    @ApiResponse(responseCode = "200", description = "Статус изменён")
    @ApiResponse(responseCode = "404", description = "Мероприятие не найдено",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Недопустимый переход статуса",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PatchMapping("/{id}/status")
    public EventResponse changeStatus(@Parameter(description = "ID мероприятия") @PathVariable UUID id,
                                      @Valid @RequestBody ChangeEventStatusRequest request) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }
}
