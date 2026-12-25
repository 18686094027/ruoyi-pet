package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockRecord;
import org.dromara.biz.inventory.service.InventoryService;
import org.dromara.biz.inventory.service.StockRecordService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 库存并发一致性回归（对应 2026-12-18 13:35 修复：SET 改为 {@code quantity = quantity ± n}）。
 * <p>
 * 忠实内存表：getById 睡 5ms 放大竞态窗口；update 在锁内原子完成「WHERE 条件判断 + 相对增减」，
 * 等价于 {@code UPDATE inventory SET quantity = quantity ± n WHERE id=? AND quantity >= n}。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryConcurrencyTest {

    private static final int THREADS = 20;
    private static final int QTY = 10;
    private static final Pattern RELATIVE_SET =
        Pattern.compile("quantity=quantity([+-])(\\d+)", Pattern.CASE_INSENSITIVE);

    @Mock
    private StockRecordService stockRecordService;

    @Mock
    private org.dromara.biz.inventory.support.StoreScope storeScope;

    private final Object lock = new Object();
    private Inventory row;

    @BeforeAll
    static void warmUpLambdaCache() {
        org.apache.ibatis.builder.MapperBuilderAssistant assistant =
            new org.apache.ibatis.builder.MapperBuilderAssistant(new com.baomidou.mybatisplus.core.MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.inventory.mapper.InventoryMapper");
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, Inventory.class);
    }

    @BeforeEach
    void setUp() {
        row = new Inventory();
        row.setId(1L);
        row.setProductId(100L);
        row.setWarehouseId(2L);
        row.setQuantity(1000);
        row.setWarningQty(5);
    }

    private int deltaOf(Wrapper<Inventory> wrapper) {
        String set = wrapper.getSqlSet();
        assertTrue(set != null, "UPDATE 缺少 SET 子句");
        Matcher m = RELATIVE_SET.matcher(set.replace(" ", ""));
        assertTrue(m.find(), "SET 应为相对增减 quantity = quantity ± n，实际: " + set);
        int n = Integer.parseInt(m.group(2));
        return "-".equals(m.group(1)) ? -n : n;
    }

    private InventoryService faithfulService(boolean stockOut) {
        InventoryService service = mock(InventoryService.class);
        when(service.getById(1L)).thenAnswer(inv -> {
            Thread.sleep(5);
            synchronized (lock) {
                Inventory copy = new Inventory();
                copy.setId(row.getId());
                copy.setProductId(row.getProductId());
                copy.setWarehouseId(row.getWarehouseId());
                copy.setQuantity(row.getQuantity());
                copy.setWarningQty(row.getWarningQty());
                return copy;
            }
        });
        when(service.update(isNull(), any(Wrapper.class))).thenAnswer(inv -> {
            LambdaUpdateWrapper<Inventory> wrapper = inv.getArgument(1);
            int delta = deltaOf(wrapper);
            synchronized (lock) {
                // 出库带 WHERE quantity >= n；入库只有 id 条件，但相对自增本身是可交换的
                if (stockOut && row.getQuantity() < -delta) return false;
                row.setQuantity(row.getQuantity() + delta);
            }
            return true;
        });
        return service;
    }

    private int run(InventoryController controller, AtomicInteger ok, AtomicInteger rejected) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        controller.stockIn(1L, QTY, null, "并发入库");
                        ok.incrementAndGet();
                    } catch (Exception e) {
                        rejected.incrementAndGet();
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertTrue(done.await(30, TimeUnit.SECONDS), "并发任务超时");
        } finally {
            pool.shutdownNow();
        }
        return row.getQuantity();
    }

    private int runStockOut(InventoryController controller, AtomicInteger ok, AtomicInteger rejected) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        controller.stockOut(1L, QTY, "并发出库");
                        ok.incrementAndGet();
                    } catch (Exception e) {
                        rejected.incrementAndGet();
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertTrue(done.await(30, TimeUnit.SECONDS), "并发任务超时");
        } finally {
            pool.shutdownNow();
        }
        return row.getQuantity();
    }

    @Test
    @DisplayName("INV-04 FIXED: 20 并发各入库 10 件，最终正好 +200（无丢失更新）")
    void concurrentStockIn_noLostUpdate() throws Exception {
        InventoryController controller =
            new InventoryController(faithfulService(false), stockRecordService, storeScope);
        when(stockRecordService.save(any(StockRecord.class))).thenReturn(true);

        AtomicInteger ok = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        int finalQty = run(controller, ok, rejected);

        assertEquals(THREADS, ok.get(), "全部入库请求都应成功");
        assertEquals(1000 + THREADS * QTY, finalQty, "并发入库不能丢件");
    }

    @Test
    @DisplayName("INV-04 FIXED: 20 并发各出库 10 件，库存正好 1000 → 800")
    void concurrentStockOut_noLostDecrement() throws Exception {
        InventoryController controller =
            new InventoryController(faithfulService(true), stockRecordService, storeScope);
        when(stockRecordService.save(any(StockRecord.class))).thenReturn(true);

        AtomicInteger ok = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        int finalQty = runStockOut(controller, ok, rejected);

        assertEquals(THREADS, ok.get(), "库存充足时全部出库都应成功");
        assertEquals(1000 - THREADS * QTY, finalQty, "每次出库都必须真实扣减");
    }

    @Test
    @DisplayName("INV-01 回归: 库存 100 时 20 并发各出库 10 件，只放行 10 次，不超卖")
    void concurrentStockOut_noOversell() throws Exception {
        row.setQuantity(100);
        InventoryController controller =
            new InventoryController(faithfulService(true), stockRecordService, storeScope);
        when(stockRecordService.save(any(StockRecord.class))).thenReturn(true);

        AtomicInteger ok = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        int finalQty = runStockOut(controller, ok, rejected);

        assertEquals(0, finalQty, "库存不能被扣成负数");
        assertEquals(10, ok.get(), "100 件库存只能满足 10 次出库");
        assertEquals(THREADS - 10, rejected.get(), "其余请求应收到库存不足");
    }
}
