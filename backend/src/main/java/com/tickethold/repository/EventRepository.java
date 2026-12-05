package com.tickethold.repository;

import com.tickethold.model.entity.Event;
import com.tickethold.model.entity.EventStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> {

  /** GET /api/events: мероприятия в продаже за период. */
  Page<Event> findByStatusAndDateBetween(EventStatus status, OffsetDateTime from, OffsetDateTime to, Pageable pageable);
}
