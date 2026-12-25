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
public class PetServiceOrderSchemaRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        addColumnIfNotExists("pet_service_order", "appointment_id",
            "ALTER TABLE pet_service_order ADD COLUMN appointment_id bigint DEFAULT NULL COMMENT '关联预约ID' AFTER store_id");
        addColumnIfNotExists("appointment", "service_order_id",
            "ALTER TABLE appointment ADD COLUMN service_order_id bigint DEFAULT NULL COMMENT '关联服务订单ID'");
    }

    private void addColumnIfNotExists(String table, String column, String ddl) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class, table, column
            );
            if (count == null || count == 0) {
                jdbcTemplate.execute(ddl);
                log.info("[Schema] {}.{} 补列成功", table, column);
            }
        } catch (Exception e) {
            log.warn("[Schema] {}.{} 补列失败: {}", table, column, e.getMessage());
        }
    }
}
