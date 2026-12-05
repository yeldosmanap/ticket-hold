import { request } from './http'
import {
  normalizeEvent,
  normalizePage,
  normalizeReservation,
  normalizeSeatMap,
  normalizeList,
} from './normalize'

/** Все эндпоинты из ТЗ. Других запросов фронт не делает. */
export const api = {
  // GET /api/events?from=&to=&page=
  listEvents: ({ from, to, page, size } = {}) =>
    request('GET', '/api/events', { query: { from, to, page, size } }).then((r) =>
      normalizePage(r.data, normalizeEvent),
    ),

  // GET /api/events/{id}/seats
  getSeats: (eventId) => request('GET', `/api/events/${eventId}/seats`).then((r) => normalizeSeatMap(r.data)),

  // POST /api/admin/events
  createEvent: (body) => request('POST', '/api/admin/events', { body }).then((r) => r.data),

  // PATCH /api/admin/events/{id}/status
  changeEventStatus: (eventId, status) =>
    request('PATCH', `/api/admin/events/${eventId}/status`, { body: { status } }).then((r) => r.data),

  // POST /api/reservations  (Idempotency-Key обязателен)
  reserve: (eventId, seatIds, idempotencyKey) =>
    request('POST', '/api/reservations', {
      body: { eventId, seatIds },
      headers: { 'Idempotency-Key': idempotencyKey },
    }).then((r) => ({ status: r.status, reservation: r.data ? normalizeReservation(r.data) : null })),

  // POST /api/reservations/{id}/confirm
  confirm: (id) => request('POST', `/api/reservations/${id}/confirm`).then((r) => r.data),

  // DELETE /api/reservations/{id}
  cancel: (id) => request('DELETE', `/api/reservations/${id}`).then((r) => r.data),

  // GET /api/reservations/my
  myReservations: (opts) =>
    request('GET', '/api/reservations/my', opts).then((r) => normalizeList(r.data, normalizeReservation)),
}
