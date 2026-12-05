# CLAUDE.md: frontend

Простая SPA на Vue для ручной проверки API TicketHold. ТЗ: `../TICKET.md`. API и авторизация описаны в `../backend/CLAUDE.md`.
Общение с пользователем на русском. Тексты интерфейса тоже на русском.

## Стек

Vue 3 (`<script setup>`, Composition API), Vue Router 4 (history mode), Vite 6, oidc-client-ts 3.
Только JavaScript, без TypeScript, UI-библиотек и state-менеджеров. Стили — один файл `src/styles.css`
с CSS-переменными и тёмной темой через `prefers-color-scheme`.

## Команды

```bash
npm install
npm run dev        # http://localhost:5173, /api/* проксируется на :8080
npm run build      # проверка сборки, результат в dist/
```

Для работы нужны backend на `:8080` и Keycloak на `:8081` (`cd ../backend && docker compose up -d ...`).
Переменные окружения: `VITE_API_TARGET` (адрес бэкенда для прокси), `VITE_OIDC_AUTHORITY`, `VITE_OIDC_CLIENT_ID`.

## Структура

```
src/
├── main.js, App.vue          шапка, навигация по роли, тосты
├── router.js                 маршруты; guard ждёт authReady и требует вход для meta.requiresAuth
├── auth.js                   OIDC: UserManager, сессия { header, username, role }, login/logout
├── api/http.js               fetch-обёртка: Bearer-токен, ProblemDetail → ApiError, 401 → выход и /login
├── api/index.js              все эндпоинты из ТЗ, других запросов нет
├── api/normalize.js          ЕДИНСТВЕННОЕ место, которое знает форму JSON бэкенда
├── toast.js, format.js       уведомления, форматирование дат и денег, генерация Idempotency-Key
├── components/               SeatMap (схема зала), Countdown (таймер брони)
└── views/                    Events, EventSeats, MyReservations, Admin, Login, Callback
```

## Соглашения

- **Контракт с бэкендом** меняется только в `api/normalize.js`. Компоненты работают с нормализованными
  объектами (`event.name`, `seat.row`, `seat.number`, `reservation.total` …) и не читают сырой JSON.
- Новые запросы добавляются в `api/index.js` через `request()` из `api/http.js`. `fetch` в компонентах напрямую не вызывать.
- Ошибки показываются через `describeError(err)` и `toast(...)`. Коды 409, 410, 422 и 429 обрабатываются явно.
- Id в API имеют тип `UUID` (строки). Не приводить их к `Number`.
- `localStorage` и `sessionStorage` использовать только внутри `try/catch`.
- После изменений проверять сборку через `npm run build`.

## Авторизация (Keycloak через OIDC)

- Authorization Code + PKCE через `oidc-client-ts`, `keycloak-js` не используется. Клиент `tickethold-frontend`.
- Порядок входа: `/login` → `login(redirect)` → страница Keycloak → `/callback` → `completeLogin()` → возврат на `redirect`.
- Токены хранятся в `sessionStorage`, access token обновляется по refresh token (`automaticSilentRenew`).
- Роль берётся из claim `roles` access token'а. Она влияет только на меню и кнопки, права проверяет бэкенд.
- «Выйти» вызывает `logoutEverywhere()` (signoutRedirect, завершает SSO-сессию). Ответ 401 от API вызывает
  локальный `logout()` и переход на `/login`.
- Тестовые пользователи: `user/user`, `user2/user2` (USER), `admin/admin` (ADMIN).

## Особенности экранов

- **Карта мест** обновляется каждые 3 секунды. Выбрать можно не больше 6 мест. Idempotency-Key генерируется заново
  при каждом изменении выбора, но его можно зафиксировать, чтобы вручную проверить повтор запроса (тот же ответ) и 422.
- **Мои брони**: кнопка «Оплатить» активна и после истечения таймера, чтобы проверить ответ 410.
- **Админка**: тело `POST /api/admin/events` собирается формой, и его можно отредактировать как JSON.
  Эндпоинта со списком DRAFT-мероприятий в ТЗ нет, поэтому созданные события запоминаются в `localStorage`.
