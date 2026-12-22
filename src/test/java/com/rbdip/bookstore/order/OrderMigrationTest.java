package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;

@Sql(statements = "DROP SCHEMA IF EXISTS lab2_migration CASCADE",
        executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
class OrderMigrationTest extends AbstractIntegrationTest {

    @Test
    void migratesExistingOrdersAndRestoresMissingProducts() {
        // Отдельная схема в тестовом контейнере позволяет начать с V1.
        var migrations = Flyway.configure().dataSource(jdbcTemplate.getDataSource()).defaultSchema("lab2_migration");
        migrations.target("1").load().migrate();
        jdbcTemplate.update("""
                INSERT INTO lab2_migration.orders (customer_full_name, customer_address, customer_phone)
                VALUES ('Anna', NULL, NULL), ('Anna', NULL, NULL), ('Anna', 'Moscow', NULL)
                """);
        jdbcTemplate.update("""
                INSERT INTO lab2_migration.products (name, price)
                VALUES ('Book', 20), ('Book', 10), ('Book', 10)
                """);
        jdbcTemplate.update("""
                INSERT INTO lab2_migration.order_items (order_id, product_name, product_price, quantity)
                VALUES (1, 'Book', 10, 2), (2, 'Old book', 5, 1), (3, 'Old book', 5, 3)
                """);

        migrations.target("2").load().migrate();

        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM lab2_migration.customers", Long.class))
                .isEqualTo(2L);
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM lab2_migration.products", Long.class))
                .isEqualTo(4L);
        assertThat(jdbcTemplate.queryForList("""
                SELECT concat_ws('/', c.full_name, c.address, p.id, p.name, p.price, i.quantity)
                FROM lab2_migration.orders o
                JOIN lab2_migration.customers c ON c.id = o.customer_id
                JOIN lab2_migration.order_items i ON i.order_id = o.id
                JOIN lab2_migration.products p ON p.id = i.product_id
                ORDER BY o.id
                """, String.class)).containsExactly(
                        "Anna/2/Book/10.00/2", "Anna/4/Old book/5.00/1", "Anna/Moscow/4/Old book/5.00/3");
    }

    @Test
    void backfillsExistingNamesAndKeepsBothFormatsInSyncUntilContract() {
        var migrations = Flyway.configure().dataSource(jdbcTemplate.getDataSource()).defaultSchema("lab2_migration");
        migrations.target("2").load().migrate();
        jdbcTemplate.update("""
                INSERT INTO lab2_migration.customers (full_name)
                VALUES ('Anna de Vries'), ('Иван'), ('Иван  Петров'), ('Иван ')
                """);

        migrations.target("5").load().migrate();

        assertThat(jdbcTemplate.queryForList("""
                SELECT first_name || '/' || last_name FROM lab2_migration.customers ORDER BY id
                """, String.class)).containsExactly("Anna/de Vries", "Иван/", "Иван/ Петров", "Иван /");
        jdbcTemplate.update("UPDATE lab2_migration.customers SET full_name = 'Jan de Wit' WHERE id = 1");
        jdbcTemplate.update("UPDATE lab2_migration.customers SET last_name = 'Смирнов' WHERE id = 2");
        assertThat(jdbcTemplate.queryForObject(
                "SELECT full_name FROM lab2_migration.customers WHERE id = 2", String.class))
                .isEqualTo("Иван Смирнов");

        migrations.target("6").load().migrate();

        assertThat(jdbcTemplate.queryForObject("""
                SELECT first_name || '/' || last_name FROM lab2_migration.customers WHERE id = 1
                """, String.class)).isEqualTo("Jan/de Wit");
    }
}
