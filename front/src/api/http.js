import { auth, logout } from '../auth'
import router from '../router'

/** Ошибка HTTP. problem — тело ответа (ожидается RFC 7807 ProblemDetail). */
export class ApiError extends Error {
  constructor(status, problem, headers) {
    super(problem?.detail || problem?.title || (status ? `HTTP ${status}` : 'Сетевая ошибка'))
    this.status = status
    this.problem = problem ?? {}
    this.headers = headers
  }
}

/**
 * Обёртка над fetch: подставляет Authorization, сериализует JSON, разбирает ProblemDetail.
 * Возвращает { status, data, headers } или бросает ApiError.
 */
export async function request(method, path, { body, query, headers = {}, skipAuthRedirect = false } = {}) {
  const params = new URLSearchParams()
  for (const [k, v] of Object.entries(query ?? {})) {
    if (v !== undefined && v !== null && v !== '') params.set(k, v)
  }
  const url = params.size ? `${path}?${params}` : path

  const h = { Accept: 'application/json, application/problem+json', ...headers }
  if (auth.session?.header) h.Authorization = auth.session.header
  if (body !== undefined) h['Content-Type'] = 'application/json'

  let res
  try {
    res = await fetch(url, {
      method,
      headers: h,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch (e) {
    throw new ApiError(0, { title: 'Бэкенд недоступен', detail: `Не удалось выполнить запрос: ${e.message}` })
  }

  const text = await res.text()
  let data = null
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = { detail: text }
    }
  }

  if (res.status === 401 && !skipAuthRedirect) {
    logout()
    router.push({ name: 'login', query: { redirect: router.currentRoute.value.fullPath } })
  }
  if (!res.ok) throw new ApiError(res.status, data, res.headers)
  return { status: res.status, data, headers: res.headers }
}

/** Человекочитаемое сообщение по коду ответа (для тостов). */
export function describeError(err) {
  const s = err?.status
  const detail = err?.problem?.detail || err?.problem?.title
  const byStatus = {
    0: 'Бэкенд недоступен',
    400: 'Некорректный запрос',
    401: 'Нужно войти',
    403: 'Недостаточно прав',
    404: 'Не найдено',
    409: 'Конфликт',
    410: 'Бронь истекла',
    422: 'Idempotency-Key уже использован с другим телом запроса',
    429: 'Слишком много попыток',
  }
  const base = byStatus[s] ?? (s >= 500 ? 'Ошибка сервера' : `Ошибка ${s}`)
  return detail && detail !== base ? `${base}: ${detail}` : base
}
