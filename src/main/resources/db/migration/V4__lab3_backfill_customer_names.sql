-- Используем тот же триггер, что и при записи из старой версии приложения.
UPDATE customers SET full_name = full_name
WHERE first_name IS NULL OR last_name IS NULL;

ALTER TABLE customers VALIDATE CONSTRAINT customer_names_present;
