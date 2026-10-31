# qPortal (ЦОНИТ) — бэкенд

Spring Boot 2.7 · Java 11 · PostgreSQL · JWT

## Запуск

1. Все настройки — в `src/main/resources/application.properties` (БД, ключ JWT, Өрлеу, Halyk). Репозиторий держите приватным.
2. Создайте в PostgreSQL базу `qportal_db` (таблицы создаст Hibernate).
3. Запуск: `WebPortalApplication` в IDEA или `mvn spring-boot:run`. Профиль `dev` включает тестовую оплату.
4. Тесты: `mvn test` (юнит-тесты, БД не нужна).

После деплоя один раз выполните скрипты из папки `db/` (по порядку дат).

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

## Оплата картой (Halyk ePay — как в Telegram-боте)

- `POST /api/student/orders {subjectId}` — заказ на курс; `POST /api/student/contests/nominations/{id}/order` — участие в конкурсе.
- `POST /api/student/orders/{id}/halyk` — токен на счёт и параметры; фронтенд подключает `payment-api.js` банка и вызывает `halyk.pay(...)`.
- Банк возвращает на `{app.site-url}/payment/result?order=…`; фронтенд вызывает `POST /api/student/orders/{id}/check`.
- Статус подтверждается только запросом в банк (check-status). Пока заказ «в оплате», сервер опрашивает банк каждые 30 секунд в течение часа.
- `POST /api/payment/halyk/notify` — postLink (если задан `app.payment.halyk.post-link-base-url`): лишь ускоряет проверку.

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

Попыток теста — `app.quiz.max-attempts` (3). После них тест блокируется (HTTP 423) и студент получает уведомление;
администратор открывает ещё 3 попытки в кабинете администратора → «Тест заблокирован»
(`POST /api/admin/students/{userId}/courses/{subjectId}/unlock-quiz`).

## Видео

Ссылка на видео приходит в ответе `/lessons` с короткоживущим токеном,
выданным на конкретный урок (основной JWT в URL больше не передаётся).
Поддерживается перемотка (HTTP Range).

## Өрлеу LMS (реестр студентов ПК)

После сдачи итогового теста выдаётся сертификат, и студент **автоматически** уходит в реестр Өрлеу
(`POST /import`, поля по документации API). Затем по `GET /listener` сохраняется `pedId` — по нему при смене ФИО
делается `PUT /update`.

- Настройки: `app.orleu.*` (тест: `https://api-dev.orleu.edu.kz`, боевой: `https://api.orleu-edu.kz`, БИН, токен, тип курса).
- У курса должен быть код программы Өрлеу (`programmUniqueCode` из `/op`) — задаётся в «Каталог» → «Страница курса»
  (подсказки берутся из `/op`).
- Статусы: PENDING → SENT; сбой связи/5xx/401 → RETRY (повтор каждые 10 минут, до `max-retries`);
  реестр отклонил данные → FAILED (правим данные и «Отправить заново»). Ответ «Duplicate» считается успехом.
- Кабинет администратора → «Өрлеу (LMS)»: счётчики, проверка связи (`/coursetypes`), проблемные записи, повтор.
  API: `GET /api/admin/orleu`, `POST /api/admin/orleu/certificates/{id}/resend`, `GET /api/admin/orleu/ping`, `GET /api/admin/orleu/programs`.

## Модули из Word

В конструкторе «Загрузить из Word» (.docx) переводит документ в HTML прямо в браузере (mammoth): заголовки, списки,
таблицы, жирный/курсив, картинки (крупные ужимаются до 1400 px). Документ с несколькими «Заголовками 1» можно сразу
разложить на модули. Студент видит текст с тем же оформлением; Angular очищает HTML при выводе.
Старый .doc не читается — его нужно пересохранить в .docx.

## Сертификаты

- `GET /api/student/certificates` — все выданные сертификаты студента (номер, дата, часы, балл, принят ли реестром Өрлеу).
- `GET /api/student/certificates/download/{subjectId}` — сертификат (RU/KK по `?lang=`, `useStamp=false` — без печати).
- `GET /api/student/certificates/download/{subjectId}/appendix` — приложение: модули программы с часами (в бланке),
  ФИО, дата выдачи и регистрационный номер — как в Telegram-боте.

## Подтверждение e-mail (4-значный код)

После регистрации на почту уходит код (действует 15 минут, 5 попыток, повторная отправка — не чаще раза в минуту).
Пока почта не подтверждена, вход возвращает 403 `EMAIL_NOT_VERIFIED`. Старые пользователи считаются подтверждёнными.

- `POST /api/auth/verify-email {email, code}` → токены (сразу вход); `POST /api/auth/resend-code {email}`.
- Почта: `spring.mail.*` (smtp.mail.ru:465, SSL) и `app.mail.enabled=true`. Для Mail.ru в `spring.mail.password`
  нужен **пароль для внешних приложений** (Mail.ru → Настройки → Безопасность), обычный пароль ящика не подойдёт.
- Пока `app.mail.enabled=false`, письмо не отправляется — код пишется в лог (удобно для разработки).

## Телефон

Номер хранится в одном виде: `+77071234567` (+7 и 10 цифр, первая — 7). Сервер принимает и привычные записи
(«8 707 123 45 67», «+7 (707) 123-45-67») и приводит их к этому виду, всё остальное — 400 (`common/PhoneNumbers`).
Старые номера в базе приводит скрипт `db/2026-10-normalize-phones.sql`.

## Группы каталога (предметы Өрлеу)

Справочник программ (`GET /op`) хранится в таблице `portal_orleu_programs` и обновляется при старте, каждую ночь в 03:30
и кнопкой «Обновить из Өрлеу» (`POST /api/admin/orleu/programs/sync`) — аналог CourseUpdateService из бота.
Как в боте, каждая новая программа (включённая в Өрлеу) сразу становится курсом в каталоге: название из Өрлеу,
`app.orleu.default-course-hours` (80) часов, цена `app.orleu.default-course-price` (18 000 тг); отключить — `app.orleu.auto-create-courses=false`.
Курс без модулей виден с пометкой «Курс готовится», купить его нельзя (409), пока администратор не добавит модули.
Курс попадает в группу предмета своей программы, если его код совпадает с кодом из справочника (без учёта регистра и пробелов);
иначе — в группу «Другие курсы». Поля `groupKey`/`groupTitle` приходят в `/api/public/courses`.

## Перенесено из Telegram-бота

- **Конкурсы** (`/api/public/contests`, админка `/api/admin/contests`): номинации, оплата участия, номер участника 001, 002…
  При первом запуске создаётся фестиваль из бота (15 номинаций, 10 000 тг) — выключенным: обновите даты и включите.
- **Анкета студента** (`/api/student/survey`): обязательна перед обучением; выгрузка — `/api/admin/reports/survey`.
- **Смена ФИО после выдачи сертификата** — через заявку, которую подтверждает администратор (`/api/admin/name-changes`).
- **Поддержка студентов** (`/api/admin/students`): поиск по ИИН/e-mail/телефону, правка ФИО и ИИН, выдать/забрать курс.
- **Рассылка** (`/api/admin/announcements`) — объявление в «Уведомления» всем пользователям.
- **Скрыть курс из каталога** (`PUT /api/admin/courses/subjects/{id}/hidden`) — как «выключить курс» в боте.

## Роли

- `ROLE_USER` — студент
- `ROLE_ADMIN` — конструктор курсов, тесты, баннеры, отчёты
- `ROLE_SUPERADMIN` — плюс управление пользователями. Роль SUPERADMIN через API не выдаётся.

## Код подтверждения e-mail (временно выключен)

`app.mail.verification-required=false` — регистрация без 4-значного кода, после неё сразу вход.
Когда почта centr-bilim@list.ru будет настроена (пароль для внешних приложений в `spring.mail.password`
и `app.mail.enabled=true`), поставьте `app.mail.verification-required=true`.
