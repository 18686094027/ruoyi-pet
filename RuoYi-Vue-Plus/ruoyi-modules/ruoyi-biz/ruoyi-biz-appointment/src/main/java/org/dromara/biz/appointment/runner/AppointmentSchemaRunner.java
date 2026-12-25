package org.dromara.biz.appointment.runner;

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
public class AppointmentSchemaRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        if (!columnExists("appointment", "store_id")) {
            try {
                jdbcTemplate.execute("ALTER TABLE appointment ADD COLUMN store_id bigint DEFAULT NULL COMMENT '店铺ID(部门ID)' AFTER member_id");
                jdbcTemplate.execute("UPDATE appointment a JOIN member m ON a.member_id = m.id SET a.store_id = m.store_id WHERE a.store_id IS NULL");
                jdbcTemplate.execute("CREATE INDEX idx_appointment_store_id ON appointment(store_id)");
                log.info("[Schema] appointment 补列 store_id 并回填历史数据成功");
            } catch (Exception e) {
                log.warn("[Schema] appointment 补列 store_id 失败: {}", e.getMessage());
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
}
