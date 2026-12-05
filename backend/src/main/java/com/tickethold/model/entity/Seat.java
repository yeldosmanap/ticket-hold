package com.tickethold.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(
    name = "seats",
    uniqueConstraints = @UniqueConstraint(name = "uk_seats_event_row_col", columnNames = {"event_id", "row_number", "col_number"}),
    indexes = @Index(name = "idx_seats_event_status", columnList = "event_id, status"))
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Seat {

  @Id
  @GeneratedValue
  @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "event_id", nullable = false)
  private Event event;

  /** Человекочитаемая метка места, например "5-12" (ряд-место). */
  @Column(name = "seat_number", nullable = false, length = 20)
  private String seatNumber;

  @Column(name = "row_number", nullable = false)
  private Integer rowNumber;

  /** Номер места в ряду. */
  @Column(name = "col_number", nullable = false)
  private Integer colNumber;

  @Column(name = "category", nullable = false, length = 50)
  private String category;

  @Column(name = "price", nullable = false, precision = 10, scale = 2)
  private BigDecimal price;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 20)
  private SeatStatus status = SeatStatus.AVAILABLE;

  public Seat(Integer rowNumber, Integer colNumber, String category, BigDecimal price) {
    this.rowNumber = rowNumber;
    this.colNumber = colNumber;
    this.seatNumber = rowNumber + "-" + colNumber;
    this.category = category;
    this.price = price;
  }

  @Override
  public boolean equals(Object o) {
    if (this == o) return true;
    if (!(o instanceof Seat other)) return false;
    return id != null && id.equals(other.getId());
  }

  @Override
  public int hashCode() {
    return getClass().hashCode();
  }
}
