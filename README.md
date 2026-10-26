# qPortal (ЦОНИТ) — бэкенд

Spring Boot 2.7 · Java 11 · PostgreSQL · JWT

## Запуск

1. Скопируйте `.env.example` → `.env` и заполните (файл в `.gitignore`).
   Обязательные переменные: `DB_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 48`).
   Без них приложение не стартует — это сделано специально.
2. Локально: `./mvnw spring-boot:run -Dspring-boot.run.profiles=dev`
   (профиль `dev` включает подробные логи и тестовую оплату).
3. Тесты: `./mvnw test` (юнит-тесты, БД не нужна).

После первого деплоя этой версии выполните один раз `db/2026-10-normalize-languages.sql`
(приводит коды языков к RU/KZ). Новые таблицы и колонки создаст Hibernate (`ddl-auto=update`).

## Структура

```
common/      Language (RU/KZ) и резолвер языка из ?lang= / Accept-Language
config/      AppProperties (типизированные настройки app.*), CORS, часы, RestTemplate
security/    SecurityConfig, JWT (access + stream-токены), текущий пользователь
exception/   ApiException-иерархия и GlobalExceptionHandler (единый JSON {message, errors})
controller/  тонкие контроллеры: только HTTP, без бизнес-логики
service/     бизнес-логика, транзакции
dto/         запросы/ответы API с валидацией; сущности наружу не отдаются
model/       JPA-сущности
```

## Доступ к курсу

`CourseAccessService` — единое правило для уроков, видео, теста и сертификата:
доступ есть у администратора, на бесплатный курс (цена пустая или 0)
и у студента, зачисленного на курс (запись прогресса создаётся после оплаты).
Если доступа нет, API отвечает **402 Payment Required**.

## Оплата (Kaspi, заглушка)

- `POST /api/student/orders {subjectId}` — заказ; сумма берётся из цены курса на сервере.
- `POST /api/student/orders/{id}/stub-pay` — тестовая оплата, работает только при `KASPI_STUB_ENABLED=true`.
- `GET|POST /api/payment/kaspi/callback?command=check|pay&txn_id=&account=&sum=` — точка для Kaspi.
  Выключена (`KASPI_CALLBACK_ENABLED=false`) до получения спецификации; защищена белым списком IP и Basic-auth.
  Коды ответа и формат — сверить со спецификацией Kaspi (`KaspiCallbackService`).

## Тест

`POST /api/student/quiz/{subjectId}/start` → `{attemptId, questions}`;
`POST /api/student/quiz/{subjectId}/submit {attemptId, answers: {questionId: answerId}}`.
Процент считается от числа выданных вопросов, попытка принимается один раз,
сданный курс повторно не сдаётся. Порядок вариантов ответа перемешивается.

## Видео

Ссылка на видео приходит в ответе `/lessons` с короткоживущим токеном,
выданным на конкретный урок (основной JWT в URL больше не передаётся).
Поддерживается перемотка (HTTP Range).

## Роли

- `ROLE_USER` — студент
- `ROLE_ADMIN` — конструктор курсов, тесты, баннеры, отчёты
- `ROLE_SUPERADMIN` — плюс управление пользователями. Роль SUPERADMIN через API не выдаётся.
