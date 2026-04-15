# Tasks Catalog

REST-сервис для управления задачами.

## Стек

| Компонент | Технология |
|-----------|-----------|
| Язык | Kotlin 2.2 |
| Фреймворк | Spring Boot 4 (WebFlux) |
| Реактивность | Project Reactor (Mono/Flux) |
| Доступ к данным | JdbcClient + Native SQL |
| База данных | PostgreSQL 17 |
| Миграции | Flyway |
| Контейнеризация | Docker + Docker Compose |

## Запуск

### Локально

Требуется запущенный PostgreSQL. Дефолтные параметры подключения:

| Параметр | Значение |
|----------|----------|
| URL | `jdbc:postgresql://localhost:5432/tasks_catalog` |
| Username | `tasks_user` |
| Password | `tasks_password` |

Переопределить через переменные окружения `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`:

```bash
DB_URL=jdbc:postgresql://localhost:5432/mydb ./gradlew bootRun
```

Или просто запустить с дефолтами:

```bash
./gradlew bootRun
```

Сервис поднимается на `http://localhost:8080`.

### Docker Compose

```bash
docker compose up --build
```

При первом запуске:
1. Соберёт JAR через многоэтапный `Dockerfile`
2. Поднимет контейнер `postgres` (PostgreSQL 17)
3. Дождётся health check базы данных
4. Запустит приложение — Flyway накатит миграции автоматически

Сервис поднимается на `http://localhost:8080`, данные PostgreSQL сохраняются в named volume `postgres_data`.

#### Остановить контейнеры

```bash
docker compose down
```

#### Остановить и удалить данные

```bash
docker compose down -v
```

#### Переменные окружения

| Переменная | Default | Описание |
|-----------|---------|----------|
| `DB_URL` | `jdbc:postgresql://postgres:5432/tasks_catalog` | JDBC URL |
| `DB_USERNAME` | `tasks_user` | Пользователь БД |
| `DB_PASSWORD` | `tasks_password` | Пароль БД |

## API

### Создать задачу

```
POST /api/tasks
Content-Type: application/json

{
  "title": "Prepare report",
  "description": "Monthly financial report"
}
```

**Ответ:** `201 Created`

---

### Получить список задач

```
GET /api/tasks?page=0&size=10&status=NEW
```

Параметры:
- `page` (обязательный) — номер страницы, начиная с 0
- `size` (обязательный) — размер страницы
- `status` (опциональный) — фильтр по статусу: `NEW` | `IN_PROGRESS` | `DONE` | `CANCELLED`

**Ответ:** `200 OK`

```json
{
  "content": [ { ... } ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1
}
```

---

### Получить задачу по ID

```
GET /api/tasks/{id}
```

**Ответ:** `200 OK` / `404 Not Found`

---

### Обновить статус задачи

```
PATCH /api/tasks/{id}/status
Content-Type: application/json

{"status": "DONE"}
```

**Ответ:** `200 OK` / `404 Not Found`

---

### Удалить задачу

```
DELETE /api/tasks/{id}
```

**Ответ:** `204 No Content` / `404 Not Found`

## Тесты

```bash
./gradlew test
```

Для запуска тестов требуется Docker — интеграционные тесты поднимают PostgreSQL через Testcontainers.

Покрытие:
- **Service tests** — все CRUD-сценарии + граничные случаи (MockK)
- **Controller tests** — HTTP-статусы, валидация, 404 (WebTestClient + Mockito)
- **Repository tests** — интеграционные тесты на реальном PostgreSQL (@JdbcTest + Testcontainers)

## Архитектура

```
src/main/kotlin/com/example/tasks_catalog/
├── controller/         # HTTP-слой, DTO валидация
├── service/            # Бизнес-логика, Mono/Flux
├── repository/         # JdbcClient + native SQL
├── model/              # Task, TaskStatus
├── dto/                # Request/Response DTO, Mappers
└── exception/          # TaskNotFoundException, GlobalExceptionHandler
```

Блокирующие вызовы JdbcClient оборачиваются через `Schedulers.boundedElastic()`,
чтобы не блокировать event-loop Netty.
