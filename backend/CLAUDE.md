# CLAUDE.md: backend

Spring Boot API сервиса бронирования мест TicketHold. ТЗ: `../TICKET.md`. Общий README: `../README.md`.

## Как работать с владельцем проекта

- Общение на русском. Проект — подготовка к собеседованию на Senior Java Developer.
- **Бизнес-логику пишет сам пользователь**: сервисы, блокировки мест, идемпотентность, outbox publisher,
  истечение броней, кеш, rate limit, обработку ошибок. Без явной просьбы её не реализовывать.
  Можно: каркас, конфигурацию, сущности, репозитории, миграции, DTO, документацию, ревью.
- На ревью смотреть с уровня Senior: корректность под конкуренцией, транзакционные границы,
  запросы и индексы, N+1, безопасность, качество тестов.

## Стек

Java 25, Spring Boot 4.2 (модульные стартеры), Hibernate 7, PostgreSQL 18 + Flyway, Redis 8, Kafka 4.3 (KRaft),
Keycloak 26 (OAuth2 Resource Server), springdoc-openapi 3, Testcontainers 2, Lombok.

## Команды

```bash
docker compose up -d postgres redis kafka keycloak   # инфраструктура
./mvnw spring-boot:run                               # приложение на :8080
docker compose up -d --build                         # всё в Docker, включая app
./mvnw verify                                        # тесты (нужен Docker для Testcontainers)
./mvnw -o compile                                    # офлайн-компиляция из ~/.m2
docker build -t tickethold-app .                     # сборка образа, внутри Maven Central
docker compose down                                  # остановка (down -v удаляет данные)
```

## Окружение: важно

- `~/.m2/settings.xml` содержит зеркало корпоративного Nexus (`beeline-nexus`). Без VPN оно недоступно,
  без учётных данных отвечает 401. Если новые артефакты не скачиваются, проверять сборку через `docker build`
  или `./mvnw -o`. **Не менять `~/.m2/settings.xml` пользователя.**
- После неудачного импорта IntelliJ может «потерять» транзитивные зависимости. Помогает Maven → Reload All Maven Projects.
- Порты: app 8080, Keycloak 8081 (management/health 9000 внутри контейнера), Postgres 5432, Redis 6379, Kafka 9092.

## Структура (по слоям)

```
com.tickethold
├── config/          SecurityConfig (resource server, правила доступа), OpenApiConfig (Swagger + OAuth2)
├── controller/      EventController, AdminEventController, ReservationController
├── model/dto/       record-DTO запросов и ответов + PageResponse
├── model/entity/    Event, Seat, Reservation, OutboxEvent + enum'ы статусов
├── repository/      Spring Data JPA интерфейсы
└── service/         бизнес-логика (пока пусто, пишет пользователь)
```

Ресурсы: `application.yml`, `db/migration/V*__*.sql`. Realm Keycloak: `keycloak/tickethold-realm.json`.

## Соглашения

- **Схема БД только через Flyway**, `ddl-auto: validate`. Применённые миграции не редактировать, а добавлять новую
  `V{n}__описание.sql`. Сущности обязаны совпадать со схемой, иначе приложение не стартует.
- **Сущности:** id `UUID` через `@UuidGenerator(style = VERSION_7)`; `@Enumerated(EnumType.STRING)`;
  все `@ManyToOne` с `FetchType.LAZY`; Lombok `@Getter`/`@Setter` + protected no-args конструктор
  (без `@Data`); `equals`/`hashCode` по id с постоянным `hashCode` (корректно для прокси Hibernate).
  Отступ в entity/repository 2 пробела, в остальном коде 4.
- **DTO** — Java records с Bean Validation. Id в API имеют тип `UUID`.
- **Контроллеры** пока бросают `ResponseStatusException(NOT_IMPLEMENTED)`. Каждый эндпоинт описан
  `@Operation`/`@ApiResponse` с кодами из ТЗ, ошибки описаны как `ProblemDetail` (`application/problem+json`).
- **Ошибки** — RFC 7807 (`spring.mvc.problemdetails.enabled=true`). 409 при резервировании содержит
  свойство `unavailableSeatIds`, его читает фронтенд.
- **Пользователей в БД нет.** Владелец брони — `reservations.user_id` = claim `sub` из JWT:
  `@AuthenticationPrincipal Jwt jwt` → `UUID.fromString(jwt.getSubject())`. Чужая бронь отдаёт 404
  (`ReservationRepository.findByIdAndUserId`).
- Транзакции не должны содержать внешних вызовов (Kafka, Redis). События идут через таблицу `outbox_events`.

## Безопасность (Keycloak, OAuth2)

- `spring-boot-starter-security-oauth2-resource-server`. Проверяются подпись (JWKS), `iss`, `aud=tickethold-api`, `exp`.
- Роли realm (`USER`, `ADMIN`) mapper Keycloak кладёт в плоский claim `roles`, а `application.yml`
  (`authorities-claim-name: roles`, `authority-prefix: ROLE_`) превращает их в `ROLE_*`. Java-конвертера нет.
- Правила: публичные `GET /api/events`, `GET /api/events/*/seats`, Swagger, `/actuator/health`;
  `/api/admin/**` только ADMIN; `/api/reservations/**` только USER; остальное требует аутентификации.
- Issuer всегда `http://localhost:8081/realms/tickethold` (`KC_HOSTNAME`). Приложение в Docker берёт JWKS
  по `http://keycloak:8080/...` (переменные `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI`).
- Публичный клиент `tickethold-frontend` (PKCE, разрешён password grant для curl). Redirect URI: `localhost:5173/*`
  и `localhost:8080/swagger-ui/oauth2-redirect.html`. Пользователи: `user`, `user2` (USER), `admin` (ADMIN),
  пароль совпадает с логином.
- Keycloak работает в `start-dev` (H2). Realm импортируется при старте, изменения из консоли не сохраняются между пересозданиями.
- В тестах токен подменять через `SecurityMockMvcRequestPostProcessors.jwt()`.

## Особенности Spring Boot 4 / Testcontainers 2

- Стартеры модульные: `starter-webmvc`, `starter-flyway`, `starter-kafka`,
  `starter-security-oauth2-resource-server`, у каждого свой `*-test`.
  Без `spring-boot-starter-flyway` миграции не запускаются.
- Testcontainers 2: артефакты `testcontainers-postgresql` и т.д., класс `org.testcontainers.postgresql.PostgreSQLContainer`
  (без параметра-типа). Контейнеры описаны в `TestcontainersConfiguration` с `@ServiceConnection`.
- Postgres 18 в Docker: том монтируется в `/var/lib/postgresql`, а не в `.../data`.
