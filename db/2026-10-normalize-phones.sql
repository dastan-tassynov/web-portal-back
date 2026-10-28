-- Телефоны к единому виду +77071234567 (как теперь сохраняет сайт).
-- Трогаем только то, что однозначно похоже на номер РК: 8 707…, +7 707…, 707… ; остальное оставляем как есть.
UPDATE portal_users
SET phone_number = '+7' || right(regexp_replace(phone_number, '\D', '', 'g'), 10)
WHERE regexp_replace(phone_number, '\D', '', 'g') ~ '^[78]?7\d{9}$';
