# TicketHold

Сервис бронирования мест на концерты. Пользователь выбирает места, система удерживает их на 10 минут, за это время
нужно подтвердить покупку, иначе места освобождаются. Главное требование: одно место не продаётся дважды,
даже когда на старте продаж тысячи людей одновременно кликают на одни и те же места.

Учебное тестовое задание уровня Senior Java Developer. Полное ТЗ лежит в [`TICKET.md`](TICKET.md).

## Структура репозитория

```
ticket-hold/
├── TICKET.md        — техническое задание
├── backend/         — Spring Boot API + docker-compose (Postgres, Redis, Kafka, Keycloak)
│   └── keycloak/    — realm tickethold: роли, клиент, тестовые пользователи
└── front/           — SPA на Vue 3 для ручной проверки API
```

## Стек технологий

| Часть | Технологии |
|---|---|
| Backend | Java 25, Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation, Actuator), Maven |
| Хранилище | PostgreSQL 18 (источник истины), схема через Flyway, Hibernate 7 только валидирует её |
| Кеш и лимиты | Redis 8: кеш карты мест, rate limit, idempotency |
| События | Apache Kafka 4.3 (KRaft), transactional outbox → топик `reservation-events` |
| Аутентификация | Keycloak 26 (OAuth2 / OpenID Connect). Backend работает как OAuth2 Resource Server и проверяет JWT |
| Документация API | springdoc-openapi 3 (Swagger UI) |
| Тесты | JUnit 5, Testcontainers 2 (Postgres, Redis, Kafka) |
| Frontend | Vue 3, Vue Router 4, Vite 6, oidc-client-ts (Authorization Code + PKCE) |
| Инфраструктура | Docker Compose, многоэтапный Dockerfile со слоями Spring Boot |

## Требования

- Docker Desktop (Compose v2)
- Java 25. Сам Maven ставить не нужно, в проекте есть `./mvnw`
- Node.js 20+ и npm (для фронтенда)

## Порты и адреса

| Сервис | Адрес | Доступ |
|---|---|---|
| Backend API | http://localhost:8080 | |
| Swagger UI | http://localhost:8080/swagger-ui.html | Authorize → keycloak |
| Frontend | http://localhost:5173 | |
| Keycloak | http://localhost:8081 | консоль `admin` / `admin` |
| PostgreSQL | localhost:5432 | БД, логин и пароль: `tickethold` |
| Redis | localhost:6379 | |
| Kafka | localhost:9092 (из Docker: `kafka:29092`) | |

Тестовые пользователи realm `tickethold`:

| Логин / пароль | Роль |
|---|---|
| `user` / `user` | USER |
| `user2` / `user2` | USER |
| `admin` / `admin` | ADMIN |

## Запуск

### Всё вместе

```bash
# 1. Инфраструктура и backend в Docker
cd backend
docker compose up -d --build

# 2. Frontend (в другом терминале)
cd front
npm install
npm run dev
```

Откройте http://localhost:5173 и войдите, например, как `user` / `user`. Остановка: `docker compose down`,
данные Postgres сохраняются в томе. `docker compose down -v` удаляет и их.

### Только backend

Вариант A: всё в Docker.

```bash
cd backend
docker compose up -d --build
```

Вариант B: инфраструктура в Docker, приложение из IDE или терминала (удобно для отладки).

```bash
cd backend
docker compose up -d postgres redis kafka keycloak
./mvnw spring-boot:run          # или запустить TicketHoldApplication в IntelliJ
```

Проверка:

```bash
curl localhost:8080/actuator/health

TOKEN=$(curl -s -X POST localhost:8081/realms/tickethold/protocol/openid-connect/token \
  -d grant_type=password -d client_id=tickethold-frontend -d username=user -d password=user | jq -r .access_token)
curl -H "Authorization: Bearer $TOKEN" localhost:8080/api/reservations/my
```

Тесты (нужен запущенный Docker, Testcontainers сам поднимает Postgres, Redis и Kafka):

```bash
./mvnw verify
```

### Только frontend

Нужны запущенные backend на `:8080` и Keycloak на `:8081`.

```bash
cd front
npm install
npm run dev                     # http://localhost:5173
npm run build                   # production-сборка в dist/
```

Запросы на `/api/*` Vite проксирует на `http://localhost:8080`. Другой адрес можно задать через `VITE_API_TARGET`.
Подробности в [`front/README.md`](front/README.md).

## API

| Метод | Путь | Доступ | Описание |
|---|---|---|---|
| POST | `/api/admin/events` | ADMIN | Создать мероприятие и сгенерировать места |
| PATCH | `/api/admin/events/{id}/status` | ADMIN | Открыть или закрыть продажи |
| GET | `/api/events?from=&to=&page=` | все | Мероприятия в продаже |
| GET | `/api/events/{id}/seats` | все | Карта мест |
| POST | `/api/reservations` | USER | Удержать места (заголовок `Idempotency-Key`) |
| POST | `/api/reservations/{id}/confirm` | владелец | Подтвердить покупку |
| DELETE | `/api/reservations/{id}` | владелец | Отменить удержание |
| GET | `/api/reservations/my` | USER | Мои брони |

Полное описание с кодами ответов есть в Swagger UI. Ошибки возвращаются в формате RFC 7807 (ProblemDetail).

## Состояние проекта

Готовы каркас, REST-контракт, схема БД, JPA-сущности, репозитории, авторизация, Docker-окружение и фронтенд.
Бизнес-логика (сервисы, блокировки мест, идемпотентность, outbox publisher, истечение броней, кеш и rate limit)
ещё в работе, поэтому эндпоинты пока отвечают `501 Not Implemented`.
