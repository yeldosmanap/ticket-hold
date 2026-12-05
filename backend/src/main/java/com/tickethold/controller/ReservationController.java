package com.tickethold.controller;

import com.tickethold.model.dto.CreateReservationRequest;
import com.tickethold.model.dto.ReservationResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

/**
 * Брони пользователя (роль USER). Чужая бронь — 404.
 * Текущий пользователь — access token Keycloak: id владельца = UUID.fromString(jwt.getSubject()),
 * имя для отображения = jwt.getClaimAsString("preferred_username").
 */
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservations", description = "Удержание мест, подтверждение и отмена броней (роль USER)")
@ApiResponse(responseCode = "401", description = "Не аутентифицирован", content = @Content)
@ApiResponse(responseCode = "403", description = "Нет роли USER", content = @Content)
public class ReservationController {

    /**
     * POST /api/reservations — атомарно удержать места на 10 минут.
     * 201 — создана; 409 — часть мест недоступна (ProblemDetail со списком);
     * повтор с тем же Idempotency-Key — тот же ответ; тот же ключ с другим телом — 422; 429 — rate limit.
     */
    @Operation(summary = "Удержать места",
            description = "Атомарно удерживает до 6 мест на 10 минут: либо все, либо ни одного. "
                    + "Повтор с тем же Idempotency-Key возвращает тот же ответ и не создаёт вторую бронь.")
    @ApiResponse(responseCode = "201", description = "Места удержаны")
    @ApiResponse(responseCode = "400", description = "Ошибка валидации или нет заголовка Idempotency-Key",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Часть мест недоступна; их id в свойстве unavailableSeatIds",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "422", description = "Idempotency-Key уже использован с другим телом запроса",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "429", description = "Больше 10 попыток резервирования в минуту",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    public ResponseEntity<ReservationResponse> hold(
            @Parameter(description = "Уникальный ключ запроса (UUID), хранится ~24 часа",
                    example = "3f2b8c1e-7a4d-4e9b-9c1a-2d5e6f7a8b9c")
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateReservationRequest request,
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    /** POST /api/reservations/{id}/confirm — подтвердить покупку. Истёкшая бронь — 410 Gone. */
    @Operation(summary = "Подтвердить покупку", description = "Оплата считается мгновенной и успешной.")
    @ApiResponse(responseCode = "200", description = "Бронь подтверждена")
    @ApiResponse(responseCode = "404", description = "Бронь не найдена или принадлежит другому пользователю",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "410", description = "Бронь истекла",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/confirm")
    public ReservationResponse confirm(@Parameter(description = "ID брони") @PathVariable UUID id,
                                       @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    /** DELETE /api/reservations/{id} — отменить удержание. */
    @Operation(summary = "Отменить удержание")
    @ApiResponse(responseCode = "204", description = "Бронь отменена, места освобождены")
    @ApiResponse(responseCode = "404", description = "Бронь не найдена или принадлежит другому пользователю",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancel(@Parameter(description = "ID брони") @PathVariable UUID id,
                                       @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }

    /** GET /api/reservations/my — брони текущего пользователя. */
    @Operation(summary = "Мои брони", description = "Все брони текущего пользователя, новые сверху.")
    @ApiResponse(responseCode = "200", description = "Список броней")
    @GetMapping("/my")
    public List<ReservationResponse> my(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED);
    }
}
