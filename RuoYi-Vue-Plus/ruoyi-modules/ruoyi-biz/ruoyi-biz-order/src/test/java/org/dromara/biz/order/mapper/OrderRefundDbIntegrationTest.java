package org.dromara.biz.order.mapper;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.SqlSession;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.dromara.biz.order.entity.OrderRefund;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 退款确认的【真库】集成测试：验证 {@code WHERE id=? AND refund_status=0} 在 MySQL 行锁下
 * 只能让一个并发请求成功，以及 {@code selectSum} 的累计口径（含在途）是否正确。
 * <p>
 * 会自动建临时库（ry_it_xxx）并在结束后 DROP，不碰业务库；MySQL 不可用时整类跳过。
 */
class OrderRefundDbIntegrationTest {

    private static final String SERVER_URL = envOr("IT_MYSQL_SERVER",
        "jdbc:mysql://localhost:3306/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8");
    private static final String USER = envOr("IT_MYSQL_USER", "root");
    private static final String PASSWORD = envOr("IT_MYSQL_PASSWORD", "");

    private static final int THREADS = 20;
    private static final long REFUND_ID = 5L;

    private static String schema;
    private static String jdbcUrl;
    private static SqlSessionFactory factory;

    private static String envOr(String key, String def) {
        String v = System.getenv(key);
        return v == null || v.isBlank() ? def : v;
    }

    @BeforeAll
    static void setUpDatabase() throws Exception {
        boolean ok;
        try (Connection c = DriverManager.getConnection(SERVER_URL, USER, PASSWORD)) {
            ok = c.isValid(3);
        } catch (Exception e) {
            ok = false;
        }
        Assumptions.assumeTrue(ok, "本地 MySQL 不可用，跳过真库集成测试（可用 IT_MYSQL_SERVER 指定连接）");

        schema = "ry_it_refund_" + (System.currentTimeMillis() % 1_000_000);
        try (Connection c = DriverManager.getConnection(SERVER_URL, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("CREATE DATABASE " + schema + " DEFAULT CHARACTER SET utf8mb4");
        }

        jdbcUrl = SERVER_URL.replace("/?", "/" + schema + "?");
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("""
                CREATE TABLE order_refund (
                  id BIGINT AUTO_INCREMENT PRIMARY KEY,
                  tenant_id BIGINT NULL,
                  created_at DATETIME NULL,
                  updated_at DATETIME NULL,
                  deleted INT NOT NULL DEFAULT 0,
                  refund_no VARCHAR(64) NULL,
                  store_id BIGINT NULL,
                  order_id BIGINT NULL,
                  order_no VARCHAR(64) NULL,
                  member_id BIGINT NULL,
                  refund_amount DECIMAL(12,2) NULL,
                  total_amount DECIMAL(12,2) NULL,
                  refund_type INT NULL,
                  refund_reason INT NULL,
                  refund_remark VARCHAR(255) NULL,
                  refund_status INT NULL,
                  refund_time DATETIME NULL,
                  operator_id BIGINT NULL,
                  operator_name VARCHAR(64) NULL
                ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
                """);
        }

        UnpooledDataSource ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", jdbcUrl, USER, PASSWORD);
        MybatisConfiguration cfg = new MybatisConfiguration(
            new Environment("it", new JdbcTransactionFactory(), ds));
        cfg.setMapUnderscoreToCamelCase(true);
        cfg.addMapper(OrderRefundMapper.class);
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
        }
    }

    private void reset() throws Exception {
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("TRUNCATE TABLE order_refund");
            st.execute("INSERT INTO order_refund(id, tenant_id, deleted, refund_no, order_id, order_no, refund_amount, total_amount, refund_status) "
                + "VALUES (" + REFUND_ID + ", 1, 0, 'TK1', 1, 'PO1', 100.00, 100.00, 0)");
        }
    }

    private int statusOf(long id) throws Exception {
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement();
             var rs = st.executeQuery("SELECT refund_status FROM order_refund WHERE id = " + id)) {
            return rs.next() ? rs.getInt(1) : -1;
        }
    }

    @Test
    @DisplayName("真库并发确认退款：20 连接同时 confirm，只有 1 个能把 status 0 → 1")
    void concurrentConfirm_onlyOneSucceeds() throws Exception {
        reset();

        AtomicInteger affected = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        try (SqlSession session = factory.openSession(true)) {
                            OrderRefundMapper mapper = session.getMapper(OrderRefundMapper.class);
                            int rows = mapper.update(null, new LambdaUpdateWrapper<OrderRefund>()
                                .eq(OrderRefund::getId, REFUND_ID)
                                .eq(OrderRefund::getRefundStatus, 0)
                                .set(OrderRefund::getRefundStatus, 1)
                                .set(OrderRefund::getRefundTime, LocalDateTime.now()));
                            if (rows > 0) {
                                affected.incrementAndGet();
                            }
                        }
                    } catch (Exception ignored) {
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

        System.out.printf("[真库-退款确认] 20 并发，成功 %d 次，最终状态 %d%n", affected.get(), statusOf(REFUND_ID));
        assertEquals(1, affected.get(), "同一退款单只能被确认一次");
        assertEquals(1, statusOf(REFUND_ID), "状态应停在已确认");
    }

    @Test
    @DisplayName("真库累计退款金额：在途 + 已完成都计入，已拒绝不计入")
    void selectSum_countsPendingAndDone_excludesRejected() throws Exception {
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("TRUNCATE TABLE order_refund");
            st.execute("INSERT INTO order_refund(id, deleted, order_id, refund_amount, refund_status) VALUES "
                + "(1, 0, 100, 60.00, 1),"
                + "(2, 0, 100, 30.00, 0),"
                + "(3, 0, 100, 20.00, 2)");
        }

        try (SqlSession session = factory.openSession(true)) {
            OrderRefundMapper mapper = session.getMapper(OrderRefundMapper.class);

            BigDecimal inFlightAndDone = mapper.selectSum(new LambdaQueryWrapper<OrderRefund>()
                .eq(OrderRefund::getOrderId, 100L)
                .in(OrderRefund::getRefundStatus, 0, 1), "refund_amount");
            BigDecimal doneOnly = mapper.selectSum(new LambdaQueryWrapper<OrderRefund>()
                .eq(OrderRefund::getOrderId, 100L)
                .eq(OrderRefund::getRefundStatus, 1), "refund_amount");

            System.out.printf("[真库-累计退款] 在途+已完成=%s（期望 90.00），仅已完成=%s（期望 60.00）%n",
                inFlightAndDone, doneOnly);
            assertEquals(0, new BigDecimal("90.00").compareTo(inFlightAndDone),
                "在途 30 + 已完成 60 应计入，已拒绝 20 不应计入");
            assertEquals(0, new BigDecimal("60.00").compareTo(doneOnly));
        }
    }

    /**
     * REF-07（新发现）：{@code selectSum} 是自定义 {@code @Select}，{@code ew.customSqlSegment} 只带 wrapper 条件，
     * MyBatis-Plus 的 {@code @TableLogic} 逻辑删除条件不会被追加，
     * 因此已删除的退款单仍会被计入"累计已退"，导致剩余可退金额偏小、confirm 时可能提前判定全额退完。
     */
    @Test
    @DisplayName("REF-07 缺陷复现：逻辑删除（deleted=1）的退款单仍被计入累计金额")
    void selectSum_includesLogicallyDeletedRows_bug() throws Exception {
        try (Connection c = DriverManager.getConnection(jdbcUrl, USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.execute("TRUNCATE TABLE order_refund");
            st.execute("INSERT INTO order_refund(id, deleted, order_id, refund_amount, refund_status) VALUES "
                + "(1, 0, 200, 60.00, 1),"
                + "(2, 1, 200, 50.00, 1)");
        }

        try (SqlSession session = factory.openSession(true)) {
            OrderRefundMapper mapper = session.getMapper(OrderRefundMapper.class);
            BigDecimal sum = mapper.selectSum(new LambdaQueryWrapper<OrderRefund>()
                .eq(OrderRefund::getOrderId, 200L)
                .eq(OrderRefund::getRefundStatus, 1), "refund_amount");

            System.out.printf("[真库-逻辑删除] 累计=%s（业务期望 60.00，实际把已删除的 50 也算进来了）%n", sum);
            assertTrue(sum.compareTo(new BigDecimal("60.00")) > 0,
                "若此处失败说明 selectSum 已补 deleted=0 过滤，请把本用例改成回归断言。实际: " + sum);
        }
    }
}
