package org.dromara.biz.common.runner;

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
public class StorePaymentSchemaRunner implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        createTableIfNotExists();
        createQrCodeTableIfNotExists();
        addColumnIfNotExists("cashier_order", "pay_mch_id",
                "ALTER TABLE cashier_order ADD COLUMN pay_mch_id varchar(64) DEFAULT NULL COMMENT '收款商户号' AFTER pay_type");
        addColumnIfNotExists("store_payment_config", "qr_code_url",
                "ALTER TABLE store_payment_config ADD COLUMN qr_code_url varchar(512) DEFAULT NULL COMMENT '收款码图片URL' AFTER is_default");
    }

    private void createTableIfNotExists() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'store_payment_config'",
                Integer.class
            );
            if (count != null && count > 0) {
                return;
            }
            String sql = "CREATE TABLE store_payment_config (" +
                    "id bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                    "tenant_id bigint DEFAULT NULL COMMENT '租户ID'," +
                    "store_id bigint NOT NULL COMMENT '所属店铺ID'," +
                    "channel int NOT NULL COMMENT '收款渠道: 1-微信 2-支付宝'," +
                    "mch_id varchar(64) DEFAULT NULL COMMENT '商户号'," +
                    "app_id varchar(64) DEFAULT NULL COMMENT '应用ID'," +
                    "api_key_enc varchar(512) DEFAULT NULL COMMENT 'API密钥(加密存储)'," +
                    "sub_mch_id varchar(64) DEFAULT NULL COMMENT '子商户号(服务商模式)'," +
                    "mch_name varchar(128) DEFAULT NULL COMMENT '商户名称(便于识别)'," +
                    "status int DEFAULT 1 COMMENT '状态: 0-禁用 1-启用'," +
                    "is_default int DEFAULT 0 COMMENT '是否该渠道默认: 0-否 1-是'," +
                    "remark varchar(255) DEFAULT NULL COMMENT '备注'," +
                    "created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                    "updated_at datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'," +
                    "deleted int DEFAULT 0 COMMENT '删除标记'," +
                    "PRIMARY KEY (id)," +
                    "KEY idx_store_channel (store_id, channel)," +
                    "KEY idx_tenant (tenant_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺收款账户配置'";
            jdbcTemplate.execute(sql);
            log.info("[Schema] store_payment_config 建表成功");
        } catch (Exception e) {
            log.warn("[Schema] store_payment_config 建表失败: {}", e.getMessage());
        }
    }

    private void addColumnIfNotExists(String table, String column, String alterSql) {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                Integer.class, table, column
            );
            if (count != null && count > 0) {
                return;
            }
            jdbcTemplate.execute(alterSql);
            log.info("[Schema] {}.{} 补列成功", table, column);
        } catch (Exception e) {
            log.warn("[Schema] {}.{} 补列失败: {}", table, column, e.getMessage());
        }
    }

    private void createQrCodeTableIfNotExists() {
        try {
            Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'store_payment_qr_code'",
                Integer.class
            );
            if (count != null && count > 0) {
                return;
            }
            String sql = "CREATE TABLE store_payment_qr_code (" +
                    "id bigint NOT NULL AUTO_INCREMENT COMMENT '主键'," +
                    "tenant_id bigint DEFAULT NULL COMMENT '租户ID'," +
                    "config_id bigint NOT NULL COMMENT '关联收款配置ID'," +
                    "store_id bigint NOT NULL COMMENT '所属店铺ID'," +
                    "qr_name varchar(128) DEFAULT NULL COMMENT '收款码名称(如:店长微信码)'," +
                    "qr_code_url varchar(512) NOT NULL COMMENT '收款码图片URL'," +
                    "status int DEFAULT 1 COMMENT '状态: 0-禁用 1-启用'," +
                    "sort_order int DEFAULT 0 COMMENT '排序'," +
                    "created_at datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'," +
                    "updated_at datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'," +
                    "deleted int DEFAULT 0 COMMENT '删除标记'," +
                    "PRIMARY KEY (id)," +
                    "KEY idx_config (config_id)," +
                    "KEY idx_store (store_id)," +
                    "KEY idx_tenant (tenant_id)" +
                    ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='店铺收款码图片(一对多)'";
            jdbcTemplate.execute(sql);
            log.info("[Schema] store_payment_qr_code 建表成功");
        } catch (Exception e) {
            log.warn("[Schema] store_payment_qr_code 建表失败: {}", e.getMessage());
        }
    }
}
