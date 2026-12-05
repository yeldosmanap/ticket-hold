# TicketHold: фронтенд

Простой клиент на Vue 3 + Vite для REST API из `../TICKET.md`. Использует только эндпоинты из ТЗ.

## Запуск

```bash
cd front
npm install
npm run dev          # http://localhost:5173
```

Все запросы на `/api/*` Vite проксирует на `http://localhost:8080`, поэтому CORS на бэкенде настраивать не нужно.
Если бэкенд работает на другом адресе, адрес можно переопределить:

```bash
VITE_API_TARGET=http://localhost:8081 npm run dev
```

## Экраны

| Экран | Эндпоинты |
|---|---|
| **События** `/` — фильтр по датам, пагинация | `GET /api/events?from=&to=&page=&size=` |
| **Карта мест** `/events/:id` — выбор до 6 мест, удержание, автообновление каждые 3 с | `GET /api/events/{id}/seats`, `POST /api/reservations` |
| **Мои брони** `/reservations` — таймер до истечения, оплата и отмена | `GET /api/reservations/my`, `POST /api/reservations/{id}/confirm`, `DELETE /api/reservations/{id}` |
| **Админка** `/admin` — создание события, смена статуса | `POST /api/admin/events`, `PATCH /api/admin/events/{id}/status` |
| **Вход** `/login`, `/callback` | Keycloak (OIDC) |

## Аутентификация (Keycloak, OAuth2 / OIDC)

Вход по стандартному OpenID Connect: Authorization Code + PKCE через библиотеку
[`oidc-client-ts`](https://github.com/authts/oidc-client-ts). `keycloak-js` не используется,
фронт знает только адрес issuer'а и `client_id`, поэтому Keycloak можно заменить на любой OIDC-провайдер.

1. «Войти» → редирект на страницу входа Keycloak (`http://localhost:8081`).
2. Keycloak возвращает на `/callback?code=...`, код обменивается на токены.
3. Access token уходит в каждый запрос как `Authorization: Bearer ...`, обновляется по refresh token автоматически.
4. Роль (USER/ADMIN) берётся из claim `roles` access token'а и влияет только на меню. Права проверяет бэкенд.

Нужен запущенный Keycloak: `cd ../backend && docker compose up -d keycloak`.

| Пользователь | Пароль | Роль |
|---|---|---|
| `user` | `user` | USER |
| `user2` | `user2` | USER |
| `admin` | `admin` | ADMIN |

Адрес Keycloak и client_id можно переопределить через `VITE_OIDC_AUTHORITY` и `VITE_OIDC_CLIENT_ID`.

## Какие контракты предполагаются

В ТЗ форма DTO не задана, поэтому **весь разбор ответов собран в `src/api/normalize.js`**. Там перечислены типичные
варианты имён полей (`name`/`title`, `row`/`rowNumber`, `totalAmount`/`total` и т.п.). Если у вас поля называются иначе, достаточно поправить этот файл.

- Список событий: Spring `Page` (`content`, `totalPages`, `number`), `PagedModel` (`content`, `page{...}`) или массив.
- Карта мест: массив `Seat` или `{ event, seats }`.
- `POST /api/reservations`: тело `{ eventId, seatIds }`, заголовок `Idempotency-Key` (UUID).
- 409 при резервировании — `ProblemDetail` с id недоступных мест в свойстве `unavailableSeatIds`
  (также подходят `unavailableSeats`, `conflictingSeatIds`). Эти места подсвечиваются на карте.
- 429 — при наличии заголовка `Retry-After` его значение показывается пользователю.
- `PATCH /api/admin/events/{id}/status`: тело `{ "status": "ON_SALE" }`.
- `POST /api/admin/events`: форма собирает тело ниже. **Перед отправкой JSON можно отредактировать прямо в UI.**

```json
{
  "name": "Концерт",
  "date": "2026-12-20T14:00:00.000Z",
  "rows": 10,
  "seatsPerRow": 20,
  "categories": [
    { "name": "VIP", "price": 30000, "fromRow": 1, "toRow": 3 },
    { "name": "STANDARD", "price": 15000, "fromRow": 4, "toRow": 10 }
  ]
}
```

В ТЗ нет эндпоинта со списком всех событий (включая DRAFT). Поэтому события, созданные в админке, запоминаются
в `localStorage`, и с ними можно сразу работать: открыть или закрыть продажи.

## Ручная проверка сценариев из ТЗ

- **Идемпотентность:** на карте мест раскройте «Idempotency-Key» и включите «не менять ключ».
  Повторное удержание тех же мест должно вернуть ту же бронь. Если выбрать другие места с тем же ключом, должен прийти 422.
- **Конкурентность:** откройте одно событие в двух браузерах под разными пользователями и удержите одни и те же места.
  Второй получит 409, а конфликтные места подсветятся красным.
- **Истечение:** дождитесь, пока таймер в «Мои брони» дойдёт до нуля, и нажмите «Оплатить». Ожидается 410 Gone.
- **Чужие брони:** подставьте чужой id в `/api/reservations/{id}/confirm` через curl. Ожидается 404.
- **Rate limit:** сделайте больше 10 попыток резервирования за минуту. Ожидается 429.
