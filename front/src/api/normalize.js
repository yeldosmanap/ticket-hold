/*
 * ⚠️ Единственное место, которое знает форму JSON-ответов бэкенда.
 * ТЗ не фиксирует DTO, поэтому здесь перечислены самые вероятные названия полей.
 * Если у вас поля называются иначе, поправьте этот файл, и остальной UI заработает.
 */

const pick = (obj, ...keys) => {
  for (const k of keys) if (obj?.[k] !== undefined && obj[k] !== null) return obj[k]
  return undefined
}

export function normalizeEvent(e) {
  return {
    id: e.id,
    name: pick(e, 'name', 'title') ?? `Мероприятие #${e.id}`,
    date: pick(e, 'date', 'startsAt', 'eventDate', 'dateTime', 'startTime'),
    status: e.status,
    raw: e,
  }
}

/** Поддерживает Spring Page ({content, totalPages, number}), PagedModel ({content, page: {...}}) и голый массив. */
export function normalizePage(data, mapItem) {
  if (Array.isArray(data)) {
    return { items: data.map(mapItem), page: 0, totalPages: 1, totalElements: data.length }
  }
  const meta = data?.page && typeof data.page === 'object' ? data.page : data ?? {}
  const content = data?.content ?? data?.items ?? []
  return {
    items: content.map(mapItem),
    page: meta.number ?? 0,
    totalPages: Math.max(meta.totalPages ?? 1, 1),
    totalElements: meta.totalElements ?? content.length,
  }
}

export function normalizeSeat(s) {
  return {
    id: s.id,
    row: pick(s, 'row', 'rowNumber', 'rowNo'),
    number: pick(s, 'number', 'seatNumber', 'seatNo', 'place'),
    category: pick(s, 'category', 'categoryName'),
    price: pick(s, 'price', 'amount'),
    status: s.status,
  }
}

/** Карта мест: массив Seat, либо объект { event, seats } / { content }. */
export function normalizeSeatMap(data) {
  const list = Array.isArray(data) ? data : data?.seats ?? data?.content ?? []
  const event = !Array.isArray(data) && data?.event ? normalizeEvent(data.event) : null
  return { event, seats: list.map(normalizeSeat) }
}

export function normalizeReservation(r) {
  const seats = pick(r, 'seats', 'seatIds') ?? []
  return {
    id: r.id,
    eventId: pick(r, 'eventId') ?? r.event?.id,
    eventName: pick(r, 'eventName', 'eventTitle') ?? r.event?.name ?? r.event?.title,
    seats: seats.map((s) => (typeof s === 'object' ? normalizeSeat(s) : { id: s })),
    status: r.status,
    expiresAt: pick(r, 'expiresAt'),
    total: pick(r, 'totalAmount', 'total', 'amount', 'sum', 'totalPrice'),
    createdAt: pick(r, 'createdAt'),
    raw: r,
  }
}

export function normalizeList(data, mapItem) {
  const list = Array.isArray(data) ? data : data?.content ?? data?.items ?? []
  return list.map(mapItem)
}

/** id недоступных мест из ProblemDetail ответа 409. Spring кладёт доп. свойства на верхний уровень (или в properties). */
export function unavailableSeatIds(problem) {
  const src = { ...(problem?.properties ?? {}), ...(problem ?? {}) }
  const v = pick(src, 'unavailableSeatIds', 'unavailableSeats', 'conflictingSeatIds', 'seatIds', 'seats')
  return Array.isArray(v) ? v.map((x) => (typeof x === 'object' ? x.id : x)) : []
}
