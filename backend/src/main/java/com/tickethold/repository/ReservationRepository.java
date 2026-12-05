package com.tickethold.repository;

import com.tickethold.model.entity.Reservation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, UUID> {

  /** GET /api/reservations/my: event и seats подгружаются сразу, без N+1. */
  @EntityGraph(attributePaths = {"event", "seats"})
  List<Reservation> findByUserIdOrderByCreatedAtDesc(UUID userId);

  /** Поиск с учётом владельца: чужая бронь не находится, поэтому ответ 404. */
  @EntityGraph(attributePaths = {"event", "seats"})
  Optional<Reservation> findByIdAndUserId(UUID id, UUID userId);
}
