package org.dromara.biz.service.runner;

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
public class PetServiceItemSchemaRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        String[] checks = {"member_price", "unit", "commission_rate"};
        for (String col : checks) {
            if (!columnExists("pet_service_item", col)) {
                String sql = buildAlterSql(col);
                try {
                    jdbcTemplate.execute(sql);
                    log.info("[Schema] pet_service_item 补列成功: {}", col);
                } catch (Exception e) {
                    log.warn("[Schema] pet_service_item 补列失败 {}: {}", col, e.getMessage());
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
            case "member_price" -> "ALTER TABLE pet_service_item ADD COLUMN member_price decimal(12,2) DEFAULT NULL COMMENT '会员价' AFTER price";
            case "unit" -> "ALTER TABLE pet_service_item ADD COLUMN unit varchar(16) DEFAULT NULL COMMENT '计价单位' AFTER duration";
            case "commission_rate" -> "ALTER TABLE pet_service_item ADD COLUMN commission_rate decimal(5,2) DEFAULT NULL COMMENT '提成比率(%)' AFTER unit";
            default -> throw new IllegalArgumentException("Unknown column: " + column);
        };
    }
}
