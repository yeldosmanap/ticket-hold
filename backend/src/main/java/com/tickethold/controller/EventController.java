package com.tickethold.controller;

import com.tickethold.model.dto.EventResponse;
import com.tickethold.model.dto.PageResponse;
import com.tickethold.model.dto.SeatResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Публичные эндпоинты (доступны всем). */
@Validated
@RestController
@RequestMapping("/api/events")
@Tag(name = "Events", description = "Публичный каталог мероприятий и карта мест")
@SecurityRequirements // публичные эндпоинты: авторизация не нужна
public class EventController {

    /** GET /api/events?from=&to=&page= — мероприятия в продаже (ON_SALE), с пагинацией. */
    @Operation(summary = "Мероприятия в продаже", description = "Только события со статусом ON_SALE, с фильтром по дате и пагинацией.")
    @ApiResponse(responseCode = "200", description = "Страница мероприятий")
    @ApiResponse(responseCode = "400", description = "Некорректные параметры",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping
    public PageResponse<EventResponse> listOnSale(
            @Parameter(description = "Дата начала периода (включительно)", example = "2026-12-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Дата конца периода (включительно)", example = "2026-12-31")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Номер страницы, с 0")
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Размер страницы, 1–100")
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    /** GET /api/events/{id}/seats — карта мест с текущими статусами (горячий эндпоинт, кеш в Redis). */
    @Operation(summary = "Карта мест", description = "Все места мероприятия с текущими статусами. Данные из кеша могут отставать на несколько секунд.")
    @ApiResponse(responseCode = "200", description = "Список мест")
    @ApiResponse(responseCode = "404", description = "Мероприятие не найдено",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}/seats")
    public List<SeatResponse> seats(@Parameter(description = "ID мероприятия") @PathVariable UUID id) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }
}
