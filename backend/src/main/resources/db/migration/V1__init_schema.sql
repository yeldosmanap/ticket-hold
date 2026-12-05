-- Начальная схема TicketHold. Должна совпадать с JPA-сущностями (ddl-auto: validate).

CREATE TABLE users (
    id            UUID         PRIMARY KEY,
    username      VARCHAR(100) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_users_username UNIQUE (username)
);

CREATE TABLE events (
    id         UUID         PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    date       TIMESTAMPTZ  NOT NULL,
    status     VARCHAR(20)  NOT NULL CHECK (status IN ('DRAFT', 'ON_SALE', 'CLOSED')),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_events_status_date ON events (status, date);

CREATE TABLE seats (
    id          UUID          PRIMARY KEY,
    event_id    UUID          NOT NULL REFERENCES events (id),
    seat_number VARCHAR(20)   NOT NULL,
    row_number  INTEGER       NOT NULL,
    col_number  INTEGER       NOT NULL,
    category    VARCHAR(50)   NOT NULL,
    price       NUMERIC(10, 2) NOT NULL CHECK (price >= 0),
    status      VARCHAR(20)   NOT NULL CHECK (status IN ('AVAILABLE', 'HELD', 'SOLD')),
    CONSTRAINT uk_seats_event_row_col UNIQUE (event_id, row_number, col_number)
);
CREATE INDEX idx_seats_event_status ON seats (event_id, status);

CREATE TABLE reservations (
    id           UUID           PRIMARY KEY,
    user_id      UUID           NOT NULL REFERENCES users (id),
    event_id     UUID           NOT NULL REFERENCES events (id),
    status       VARCHAR(20)    NOT NULL CHECK (status IN ('ACTIVE', 'CONFIRMED', 'EXPIRED', 'CANCELLED')),
    expires_at   TIMESTAMPTZ    NOT NULL,
    total_amount NUMERIC(12, 2) NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX idx_reservations_user_created ON reservations (user_id, created_at);
CREATE INDEX idx_reservations_status_expires ON reservations (status, expires_at);
CREATE INDEX idx_reservations_event ON reservations (event_id);

CREATE TABLE reservation_seats (
    reservation_id UUID NOT NULL REFERENCES reservations (id),
    seat_id        UUID NOT NULL REFERENCES seats (id),
    PRIMARY KEY (reservation_id, seat_id)
);
CREATE INDEX idx_reservation_seats_seat ON reservation_seats (seat_id);

CREATE TABLE outbox_events (
    id             UUID        PRIMARY KEY,
    aggregate_type VARCHAR(50) NOT NULL,
    aggregate_id   UUID        NOT NULL,
    event_type     VARCHAR(50) NOT NULL,
    payload        JSONB       NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_at   TIMESTAMPTZ,
    attempts       INTEGER     NOT NULL DEFAULT 0
);
-- Publisher выбирает только неотправленные события: частичный индекс остаётся маленьким
CREATE INDEX idx_outbox_unpublished ON outbox_events (created_at) WHERE published_at IS NULL;
