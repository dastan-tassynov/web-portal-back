-- Выполнить один раз после деплоя версии с конкурсами и оплатой Halyk.
-- Новые таблицы и колонки создаст Hibernate (ddl-auto=update), но снять NOT NULL он не умеет:
-- заказ на участие в конкурсе не привязан к курсу.
ALTER TABLE portal_orders ALTER COLUMN subject_id DROP NOT NULL;
