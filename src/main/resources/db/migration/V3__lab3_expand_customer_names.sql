ALTER TABLE customers
    ADD COLUMN first_name VARCHAR(255),
    ADD COLUMN last_name VARCHAR(255),
    ADD CONSTRAINT customer_names_present
        CHECK (first_name IS NOT NULL AND last_name IS NOT NULL) NOT VALID;

-- Старые клиенты пишут full_name, новые — first_name и last_name.
CREATE FUNCTION sync_customer_names() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    separator_pos integer;
BEGIN
    IF NEW.full_name IS NULL OR (
        TG_OP = 'UPDATE' AND NEW.full_name IS NOT DISTINCT FROM OLD.full_name
        AND (NEW.first_name, NEW.last_name) IS DISTINCT FROM (OLD.first_name, OLD.last_name)
    ) THEN
        NEW.full_name := CASE WHEN NEW.last_name = '' THEN NEW.first_name
                              ELSE NEW.first_name || ' ' || NEW.last_name END;
    ELSE
        -- Разделяем только по первому пробелу, сохраняя составную фамилию.
        separator_pos := strpos(NEW.full_name, ' ');
        IF separator_pos > 1 AND separator_pos < length(NEW.full_name) THEN
            NEW.first_name := left(NEW.full_name, separator_pos - 1);
            NEW.last_name := substr(NEW.full_name, separator_pos + 1);
        ELSE
            NEW.first_name := NEW.full_name;
            NEW.last_name := '';
        END IF;
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER customers_sync_names
    BEFORE INSERT OR UPDATE ON customers
    FOR EACH ROW EXECUTE FUNCTION sync_customer_names();
