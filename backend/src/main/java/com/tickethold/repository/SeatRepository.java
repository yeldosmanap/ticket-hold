package com.tickethold.repository;

import com.tickethold.model.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SeatRepository extends JpaRepository<Seat, UUID> {

  /** Карта мест мероприятия. */
  List<Seat> findByEventIdOrderByRowNumberAscColNumberAsc(UUID eventId);

  /** Места из запроса на бронь, принадлежащие указанному мероприятию. */
  List<Seat> findByEventIdAndIdIn(UUID eventId, Collection<UUID> ids);
}
