-- Разовая миграция данных: приводит коды языков к единому виду RU / KZ.
-- Раньше в разных таблицах встречались 'ru', 'RU', 'kk', 'kz', 'KZ', из-за чего
-- переводы находились не всегда. Выполнить ОДИН раз после деплоя, предварительно сделав бэкап.

BEGIN;

UPDATE portal_subjects               SET language = 'KZ' WHERE lower(language) IN ('kk', 'kz', 'kaz');
UPDATE portal_subjects               SET language = 'RU' WHERE lower(language) IN ('ru', 'rus');

UPDATE portal_subject_translations   SET language = 'KZ' WHERE lower(language) IN ('kk', 'kz', 'kaz');
UPDATE portal_subject_translations   SET language = 'RU' WHERE lower(language) IN ('ru', 'rus');

UPDATE portal_lesson_translations    SET language = 'KZ' WHERE lower(language) IN ('kk', 'kz', 'kaz');
UPDATE portal_lesson_translations    SET language = 'RU' WHERE lower(language) IN ('ru', 'rus');

UPDATE portal_question_translations  SET language = 'KZ' WHERE lower(language) IN ('kk', 'kz', 'kaz');
UPDATE portal_question_translations  SET language = 'RU' WHERE lower(language) IN ('ru', 'rus');

UPDATE portal_answer_translations    SET language = 'KZ' WHERE lower(language) IN ('kk', 'kz', 'kaz');
UPDATE portal_answer_translations    SET language = 'RU' WHERE lower(language) IN ('ru', 'rus');

-- Вопросы, созданные старым конструктором, сохранялись без языка: считаем их на языке курса
UPDATE portal_question_translations qt
SET language = s.language
FROM portal_quiz_questions q
JOIN portal_subjects s ON s.id = q.subject_id
WHERE qt.question_id = q.id AND qt.language IS NULL;

UPDATE portal_answer_translations at
SET language = s.language
FROM portal_quiz_answers a
JOIN portal_quiz_questions q ON q.id = a.question_id
JOIN portal_subjects s ON s.id = q.subject_id
WHERE at.answer_id = a.id AND at.language IS NULL;

COMMIT;

-- ВНИМАНИЕ: ответы, созданные через старый конструктор тестов, сохранились с is_correct = false
-- (фронтенд слал поле isCorrect, а бэкенд ждал correct). Проверьте вопросы без правильного ответа:
--
-- SELECT q.id, q.subject_id
-- FROM portal_quiz_questions q
-- WHERE NOT EXISTS (SELECT 1 FROM portal_quiz_answers a WHERE a.question_id = q.id AND a.is_correct);
