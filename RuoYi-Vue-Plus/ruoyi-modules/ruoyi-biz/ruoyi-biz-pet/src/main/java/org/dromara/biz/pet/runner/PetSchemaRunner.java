package org.dromara.biz.pet.runner;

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
public class PetSchemaRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        String[] checks = {"store_id"};
        for (String col : checks) {
            if (!columnExists("pet", col)) {
                String sql = buildAlterSql(col);
                try {
                    jdbcTemplate.execute(sql);
                    log.info("[Schema] pet 补列成功: {}", col);
                } catch (Exception e) {
                    log.warn("[Schema] pet 补列失败 {}: {}", col, e.getMessage());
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
            case "store_id" -> "ALTER TABLE pet ADD COLUMN store_id bigint DEFAULT NULL COMMENT '所属店铺(部门)ID' AFTER member_id";
            default -> throw new IllegalArgumentException("Unknown column: " + column);
        };
    }
}
