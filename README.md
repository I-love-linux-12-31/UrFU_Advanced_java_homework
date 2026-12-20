# Media Portal CMS - Итоговое домашнее задание

Бэкенд системы управления контентом медиапортала: статьи, видео, подкасты с эпизодами и комментарии с вложенными ответами.

- **Java 21**, **Spring Boot 3.5**, Spring Web, Spring Data JPA, Spring Data MongoDB, Validation.
- **PostgreSQL 17** — статьи, видео, подкасты и эпизоды; схема создаётся миграциями **Flyway**.
- **MongoDB 7** — комментарии, вложенные ответы и гибкие метаданные.
- **Swagger UI / OpenAPI** — springdoc-openapi.
- **Тесты** — JUnit 5, Mockito, MockMvc, Testcontainers.
- **Запуск** — Docker Compose одной командой.

## Быстрый старт

Запуск приложения, PostgreSQL и MongoDB:

```bash
docker compose up --build -d
```

Проверить состояние контейнеров и логи приложения:

```bash
docker compose ps
docker compose logs -f app
```

После запуска доступны:

| Что | Адрес |
|---|---|
| API | `http://localhost:8080/api/v1` |
| Swagger UI | `http://localhost:8080/docs` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| PostgreSQL | `localhost:5432`, база `media_portal` |
| MongoDB | `localhost:27017`, база `media_portal` |

При первом запуске Flyway создаёт таблицы в пустой базе, после чего приложение стартует с `spring.jpa.hibernate.ddl-auto=validate`.

Остановка:

```bash
docker compose down
```

Остановка с удалением данных в volumes (будут удалены и база PostgreSQL, и MongoDB):

```bash
docker compose down -v
```

Порты, имена баз и пароли можно переопределить через `.env` (см. `.env.example`). Основные переменные: `APP_PORT`, `POSTGRES_PORT`, `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `MONGO_PORT`, `MONGO_DB`.

```bash
cp .env.example .env
```

## Демонстрационный сценарий

### Postman

1. Импортируйте `postman/media-portal.postman_collection.json` в Postman.
2. Убедитесь, что переменная коллекции `baseUrl` равна `http://localhost:8080`.
3. Запустите коллекцию целиком через **Run collection**.

Коллекция последовательно:

- создаёт, читает, обновляет статью, видео и подкаст;
- добавляет два эпизода и показывает их сортировку по номеру;
- создаёт комментарий к статье со сложным `metadata`, ответ и вложенный ответ второго уровня;
- получает дерево комментариев для статьи, видео и подкаста;
- демонстрирует ошибки `400`, `404` и `409`;
- в папке `7. Cleanup (DELETE)` удаляет созданные сущности и проверяет, что комментарии удалённой статьи больше недоступны.

Идентификаторы созданных объектов сохраняются в переменные коллекции автоматически.

### Входные данные

- **Статья:** `title`, `text`, `author`, `publishedAt` (ISO-8601, например `2026-01-15T10:00:00Z`).
- **Видео:** `title`, `url` (`http`/`https`), `durationSeconds` (> 0).
- **Подкаст:** `title`.
- **Эпизод:** `number` (≥ 1, уникален внутри подкаста), `title`, `audioUrl` (`http`/`https`), `durationSeconds` (> 0).
- **Комментарий:** `contentType`, `contentId`, `author`, `text`, необязательный `metadata` (любой JSON-объект).
- **Ответ:** `author`, `text`, необязательный `metadata`; тип и id контента наследуются от родительского комментария.

`PUT` полностью заменяет данные ресурса. Длительности измеряются в секундах.

### Ошибки

Ошибки возвращаются в формате RFC 9457 Problem Details (`Content-Type: application/problem+json`):

```json
{
  "type": "about:blank",
  "title": "Validation failed",
  "status": 400,
  "detail": "Request validation failed",
  "instance": "/api/v1/articles",
  "errors": [
    {"field": "title", "message": "must not be blank"}
  ]
}
```

| Статус | Когда возникает |
|---|---|
| `400` | Ошибка валидации, некорректный JSON, неверный тип параметра, отсутствует обязательный параметр |
| `404` | Не найдены статья, видео, подкаст, эпизод, комментарий или контент для комментария |
| `409` | Эпизод с таким номером уже есть в подкасте; нарушение ограничения БД |
| `500` | Непредвиденная внутренняя ошибка |

## Хранение данных

### PostgreSQL

Миграция: `src/main/resources/db/migration/V1__create_content_schema.sql`.

- `articles`, `videos`, `podcasts` — основные сущности.
- `podcast_episodes` — эпизоды; связь `@OneToMany`/`@ManyToOne` с `podcasts`, каскадное удаление, уникальность `(podcast_id, episode_number)`.

Схема изменяется только новыми миграциями Flyway; Hibernate проверяет соответствие сущностей схеме при старте.

### MongoDB

Коллекция `comments`, один документ — один комментарий:

```text
_id, contentType, contentId, parentId, author, text, createdAt, metadata
```

- `parentId` ссылается на родительский комментарий; вложенность не ограничена.
- Дерево ответов не хранится вложенными массивами, а собирается сервисом при чтении. Это упрощает добавление ответов и не раздувает один документ.
- `metadata` — `Map<String, Object>`, поэтому поддерживает вложенные объекты, массивы, числа и строки без изменения схемы. Пример: `{"source":"web","tags":["java","spring"],"reactions":{"likes":3}}`.
- Индексы: составной `(contentType, contentId, createdAt)` и индекс по `parentId`.

Связь между хранилищами проверяется приложением: перед созданием комментария, ответа или выдачей дерева проверяется наличие контента в PostgreSQL. При удалении контента публикуется событие, и после коммита PostgreSQL комментарии удаляются из MongoDB. Если MongoDB недоступна в этот момент, ошибка логируется, а удаление контента не откатывается.

## Тестирование

Требования для тестов: JDK 21+, Maven 3.9+, работающий Docker (Testcontainers поднимает `postgres:17-alpine` и `mongo:7`).

```bash
mvn test
```

- **Модульные тесты** (`*ServiceTest`): бизнес-логика сервисов на Mockito — маппинг, отсутствие объектов, конфликт номера эпизода, публикация события удаления, сборка многоуровневого дерева комментариев.
- **Интеграционные тесты** (`*ApiTest`): `@SpringBootTest` + MockMvc + Testcontainers, реальные PostgreSQL и MongoDB, Flyway на пустой базе. Проверяются успешный CRUD, статусы `201`/`204`/`400`/`404`/`409`, валидация, каскадное удаление эпизодов, комментарии для всех типов контента, вложенные ответы, гибкие метаданные и очистка комментариев после удаления контента.

Всего 38 тестов: 23 модульных и 15 интеграционных. При первом запуске Testcontainers может понадобиться время на загрузку Docker-образов.

## Локальная разработка без контейнера приложения

Требования: JDK 21+, Maven 3.9+, Docker.

```bash
# PostgreSQL и MongoDB в контейнерах
docker compose up -d db mongo

# Приложение на хосте; значения по умолчанию указывают на localhost:5432 и localhost:27017
mvn spring-boot:run
```

Переменные окружения приложения:

| Переменная | Значение по умолчанию |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/media_portal` |
| `DB_USERNAME` | `media_portal` |
| `DB_PASSWORD` | `media_portal` |
| `MONGO_URI` | `mongodb://localhost:27017/media_portal` |
| `SERVER_PORT` | `8080` |

В Docker Compose приложению передаются адреса `db` и `mongo` вместо `localhost`.

## Структура проекта

```text
src/main/java/com/reina_s/mediaportal/
  article/    статьи: сущность, репозиторий, сервис, контроллер, DTO
  video/      видео
  podcast/    подкасты и эпизоды
  comment/    комментарии MongoDB, проверка контента, сборка дерева, очистка
  common/     ContentType, события, исключения, обработчик ProblemDetail
  config/     OpenAPI и Clock
src/main/resources/
  application.yml
  db/migration/V1__create_content_schema.sql
src/test/java/com/reina_s/mediaportal/
  *ServiceTest.java   модульные тесты
  integration/        интеграционные тесты API
postman/              Postman-коллекция
docker-compose.yml    приложение + PostgreSQL + MongoDB
Dockerfile            многоступенчатая сборка Maven → JRE 21
```
