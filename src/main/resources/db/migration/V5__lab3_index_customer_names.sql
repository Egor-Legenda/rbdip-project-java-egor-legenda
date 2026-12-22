CREATE UNIQUE INDEX customers_name_contacts_idx
    ON customers (first_name, last_name, address, phone) NULLS NOT DISTINCT;
