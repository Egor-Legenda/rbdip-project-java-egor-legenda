-- Выполняется после переключения всех экземпляров приложения на новые поля.
DROP TRIGGER customers_sync_names ON customers;
DROP FUNCTION sync_customer_names();

-- Проверенное ограничение позволяет установить NOT NULL без повторного сканирования.
ALTER TABLE customers
    ALTER COLUMN first_name SET NOT NULL,
    ALTER COLUMN last_name SET NOT NULL,
    DROP COLUMN full_name;

ALTER TABLE customers DROP CONSTRAINT customer_names_present;
