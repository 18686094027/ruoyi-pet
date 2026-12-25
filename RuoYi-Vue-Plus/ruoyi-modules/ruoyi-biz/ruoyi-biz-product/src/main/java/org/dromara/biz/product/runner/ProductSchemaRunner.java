package org.dromara.biz.product.runner;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ProductSchemaRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        String[] checks = {"member_price"};
        for (String col : checks) {
            if (!columnExists("product", col)) {
                String sql = buildAlterSql(col);
                try {
                    jdbcTemplate.execute(sql);
                    log.info("[Schema] product 补列成功: {}", col);
                } catch (Exception e) {
                    log.warn("[Schema] product 补列失败 {}: {}", col, e.getMessage());
                }
            }
        }
    }

    private boolean columnExists(String table, String column) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class, table, column
            );
            return count != null && count > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private String buildAlterSql(String column) {
        return switch (column) {
            case "member_price" -> "ALTER TABLE product ADD COLUMN member_price decimal(12,2) DEFAULT NULL COMMENT '会员价' AFTER price";
            default -> throw new IllegalArgumentException("Unknown column: " + column);
        };
    }
}
