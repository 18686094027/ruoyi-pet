package org.dromara.biz.inventory.mapper;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.dromara.biz.inventory.entity.Inventory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 库存并发一致性【真库】集成测试。
 * <p>
 * 和 {@code InventoryConcurrencyTest}（Mockito 假库）的区别：这里连真实 MySQL，
 * 用 MyBatis-Plus 生成的真实 SQL（{@code UPDATE inventory SET quantity = quantity ± n WHERE ...}）
 * 跑 20 个独立连接，验证 InnoDB 行锁 + 相对更新真的不会丢件、不会超卖。
 * <p>
 * 运行前置：本机 MySQL 可用。连接信息可用环境变量覆盖：
 * IT_MYSQL_SERVER / IT_MYSQL_USER / IT_MYSQL_PASSWORD。
 * 测试会自动建一个临时库（ry_it_xxx），跑完 DROP 掉，不碰业务库。
 * MySQL 不可用时整类自动跳过（不判失败）。
 */
class InventoryDbIntegrationTest {

    private static final String SERVER_URL = envOr("IT_MYSQL_SERVER",
        "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8");
    private static final String USER = envOr("IT_MYSQL_USER", "root");
    private static final String PASSWORD = envOr("IT_MYSQL_PASSWORD", "");

    private static final int THREADS = 20;
    private static final int QTY = 10;

    private static String schema;
    private static String jdbcUrl;
    private static SqlSessionFactory factory;

    private static String envOr(String key, String def) {
        String v = System.getenv(key);
        return v == null || v.isBlank() ? def : v;
    }

    private static boolean mysqlAvailable() {
        try (Connection c = DriverManager.getConnection(SERVER_URL, USER, PASSWORD)) {
            return c.isValid(3);
        } catch (Exception e) {
            return false;
        }
    }

    @BeforeAll
    static void setUpDatabase() throws Exception {
        Assumptions.assumeTrue(mysqlAvailable(),
            "本地 MySQL 不可用，跳过真库集成测试（可用 IT_MYSQL_SERVER 指定连接）");

        schema = "ry_it_" + (System.currentTimeMillis() % 1_000_000);
        try (Connection c = DriverManager.getConnection(SERVER_URL, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("CREATE DATABASE " + schema + " DEFAULT CHARACTER SET utf8mb4");
        }

        jdbcUrl = SERVER_URL.replace("/?", "/" + schema + "?");
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("""
                CREATE TABLE inventory (
                  id BIGINT AUTO_INCREMENT PRIMARY KEY,
                  tenant_id BIGINT NULL,
                  created_at DATETIME NULL,
                  updated_at DATETIME NULL,
                  deleted INT NOT NULL DEFAULT 0,
                  warehouse_id BIGINT NULL,
                  product_id BIGINT NULL,
                  sku_id BIGINT NULL,
                  quantity INT NULL,
                  locked_qty INT NULL,
                  warning_qty INT NULL,
                  cost_price DECIMAL(12,2) NULL,
                  batch_no VARCHAR(64) NULL,
                  production_date DATE NULL,
                  expire_date DATE NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
        }

        UnpooledDataSource ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", jdbcUrl, USER, PASSWORD);
        MybatisConfiguration cfg = new MybatisConfiguration(
            new Environment("it", new JdbcTransactionFactory(), ds));
        cfg.setMapUnderscoreToCamelCase(true);
        cfg.addMapper(InventoryMapper.class);
        factory = new MybatisSqlSessionFactoryBuilder().build(cfg);
    }

    @AfterAll
    static void tearDownDatabase() {
        if (schema == null) {
            return;
        }
        try (Connection c = DriverManager.getConnection(SERVER_URL, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("DROP DATABASE IF EXISTS " + schema);
        } catch (Exception ignored) {
            // 清理失败不影响结论
        }
    }

    private void seed(int quantity) throws Exception {
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("TRUNCATE TABLE inventory");
            st.execute("INSERT INTO inventory(id, tenant_id, deleted, warehouse_id, product_id, quantity, warning_qty, cost_price) "
                + "VALUES (1, 1, 0, 2, 100, " + quantity + ", 5, 10.00)");
        }
    }

    private int currentQuantity() throws Exception {
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT quantity FROM inventory WHERE id = 1")) {
            return rs.next() ? rs.getInt(1) : -1;
        }
    }

    private int runConcurrently(boolean stockOut, AtomicInteger affectedCount) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        try (SqlSession session = factory.openSession(true)) {
                            InventoryMapper mapper = session.getMapper(InventoryMapper.class);
                            LambdaUpdateWrapper<Inventory> uw = new LambdaUpdateWrapper<>();
                            uw.eq(Inventory::getId, 1L);
                            if (stockOut) {
                                uw.ge(Inventory::getQuantity, QTY).setDecrBy(Inventory::getQuantity, QTY);
                            } else {
                                uw.setIncrBy(Inventory::getQuantity, QTY);
                            }
                            if (mapper.update(null, uw) > 0) {
                                affectedCount.incrementAndGet();
                            }
                        }
                    } catch (Exception ignored) {
                        // 连接竞争失败不计入成功
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertTrue(done.await(60, TimeUnit.SECONDS), "并发任务超时");
        } finally {
            pool.shutdownNow();
        }
        return currentQuantity();
    }

    @Test
    @DisplayName("真库并发入库：20 连接各 +10，库存 1000 → 1200，无丢失更新")
    void concurrentStockIn_noLostUpdate() throws Exception {
        seed(1000);
        AtomicInteger ok = new AtomicInteger();

        int finalQty = runConcurrently(false, ok);

        System.out.printf("[真库-入库] 成功 %d/%d，最终库存 %d（期望 %d）%n",
            ok.get(), THREADS, finalQty, 1000 + THREADS * QTY);
        assertEquals(THREADS, ok.get(), "20 次入库都应成功");
        assertEquals(1000 + THREADS * QTY, finalQty, "InnoDB 下行锁 + 相对自增不应丢件");
    }

    @Test
    @DisplayName("真库并发出库：20 连接各 -10，库存 1000 → 800")
    void concurrentStockOut_noLostDecrement() throws Exception {
        seed(1000);
        AtomicInteger ok = new AtomicInteger();

        int finalQty = runConcurrently(true, ok);

        System.out.printf("[真库-出库] 成功 %d/%d，最终库存 %d（期望 %d）%n",
            ok.get(), THREADS, finalQty, 1000 - THREADS * QTY);
        assertEquals(THREADS, ok.get(), "库存充足时 20 次出库都应成功");
        assertEquals(1000 - THREADS * QTY, finalQty, "每次出库都必须真实扣减");
    }

    @Test
    @DisplayName("真库超卖验证：库存 100 时 20 连接各 -10，只能成功 10 次，最终 0 且不为负")
    void concurrentStockOut_noOversell() throws Exception {
        seed(100);
        AtomicInteger ok = new AtomicInteger();

        int finalQty = runConcurrently(true, ok);

        System.out.printf("[真库-超卖] 成功 %d/%d，最终库存 %d%n", ok.get(), THREADS, finalQty);
        assertEquals(10, ok.get(), "100 件库存只能满足 10 次出库");
        assertEquals(0, finalQty, "库存必须正好扣到 0，不能为负");
    }
}
