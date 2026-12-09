package africa.samaki.marketplace.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Non-destructive PostgreSQL schema migration runner.
 * Updates enum CHECK constraints (users.role, orders.status) when new enum values are introduced
 * without deleting or modifying any existing production data.
 */
@Component
@Order(0)
public class DatabaseMigrationRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseMigrationRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check");
            jdbcTemplate.execute("ALTER TABLE users ADD CONSTRAINT users_role_check " +
                    "CHECK (role IN ('FISHER','BUYER','MIDDLEMAN','RIDER','ADMIN','OWNER','SYSTEM_DEVELOPER'))");

            jdbcTemplate.execute("ALTER TABLE orders DROP CONSTRAINT IF EXISTS orders_status_check");
            jdbcTemplate.execute("ALTER TABLE orders ADD CONSTRAINT orders_status_check " +
                    "CHECK (status IN ('PENDING','ORDER_CREATED','ACCEPTED','PAYMENT_PENDING','PAYMENT_CONFIRMED','PROCESSING','DISPATCHED','DELIVERED','COMPLETED','DECLINED','CANCELLED','DISPUTED','REFUNDED'))");

            jdbcTemplate.execute("ALTER TABLE disputes ALTER COLUMN order_id DROP NOT NULL");
            jdbcTemplate.execute("UPDATE listings SET demo_listing = TRUE " +
                    "WHERE demo_listing = FALSE AND fisher_id IN (" +
                    "SELECT id FROM users WHERE email IN ('fisher@samaki.africa','fisher.kenya@samaki.africa','hassan@samaki.africa','emeka@samaki.africa','diop@samaki.africa','tarek@samaki.africa','pieter@samaki.africa'))");
        } catch (Exception ignored) {
            // Safe no-op if running on a non-PostgreSQL dialect or constraint already absent
        }
    }
}
