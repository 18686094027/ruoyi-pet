package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.R;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockRecord;
import org.dromara.biz.inventory.service.InventoryService;
import org.dromara.biz.inventory.service.StockRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 库存出入库回归用例（对应 2026-12-18 11:00 修复后的实现）。
 * <p>
 * 修复点：数量必须 &gt; 0；库存不足拒绝出库；库存不存在直接拒绝；改用条件更新并判定影响行数。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryControllerTest {

    @Mock
    private InventoryService inventoryService;

    @Mock
    private StockRecordService stockRecordService;

    @Mock
    private org.dromara.biz.inventory.support.StoreScope storeScope;

    private InventoryController controller;

    @org.junit.jupiter.api.BeforeAll
    static void warmUpLambdaCache() {
        org.apache.ibatis.builder.MapperBuilderAssistant assistant =
            new org.apache.ibatis.builder.MapperBuilderAssistant(new com.baomidou.mybatisplus.core.MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.inventory.mapper.InventoryMapper");
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(assistant, Inventory.class);
    }

    @BeforeEach
    void setUp() {
        controller = new InventoryController(inventoryService, stockRecordService, storeScope);
    }

    private Inventory inventory(int quantity) {
        Inventory inv = new Inventory();
        inv.setId(1L);
        inv.setProductId(100L);
        inv.setWarehouseId(2L);
        inv.setQuantity(quantity);
        inv.setWarningQty(5);
        inv.setCostPrice(new BigDecimal("10.00"));
        return inv;
    }

    @SuppressWarnings("unchecked")
    private LambdaUpdateWrapper<Inventory> captureUpdate() {
        ArgumentCaptor<LambdaUpdateWrapper<Inventory>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(inventoryService).update(isNull(), captor.capture());
        return captor.getValue();
    }

    // ---------------- 入库 ----------------

    @Test
    @DisplayName("TC-INV-01 正常入库：库存 10 + 5 = 15，并写 IN 流水")
    void stockIn_normal() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(true);

        R<Void> result = controller.stockIn(1L, 5, new BigDecimal("11.50"), "补货");

        assertTrue(result.isSuccess());
        LambdaUpdateWrapper<Inventory> wrapper = captureUpdate();
        assertTrue(wrapper.getSqlSet().replace(" ", "").contains("quantity=quantity+5"), "入库应做相对自增: " + wrapper.getSqlSet());
        assertTrue(wrapper.getSqlSet().contains("cost_price"), "传了进价应更新成本价");

        ArgumentCaptor<StockRecord> recordCaptor = ArgumentCaptor.forClass(StockRecord.class);
        verify(stockRecordService).save(recordCaptor.capture());
        assertEquals("IN", recordCaptor.getValue().getType());
        assertEquals(5, recordCaptor.getValue().getQuantity());
    }

    @Test
    @DisplayName("INV-01 FIXED: 出库量超过库存必须拒绝，不再静默归零")
    void stockOut_exceedStock_rejected() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        // 条件更新命中 0 行（quantity >= 20 不成立）
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.stockOut(1L, 20, "领用"));

        assertEquals("库存不足，剩余 10 件，无法出库 20 件", ex.getMessage());
        verify(stockRecordService, never()).save(any(StockRecord.class));
    }

    @Test
    @DisplayName("INV-BUG-02 FIXED: 出库数量传负数被拒绝")
    void stockOut_negativeQuantity_rejected() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.stockOut(1L, -5, "刷单"));

        assertEquals("出库数量必须大于0", ex.getMessage());
        verify(inventoryService, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("INV-BUG-03 FIXED: 入库数量传负数被拒绝")
    void stockIn_negativeQuantity_rejected() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.stockIn(1L, -5, null, "刷单"));

        assertEquals("入库数量必须大于0", ex.getMessage());
        verify(inventoryService, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("TC-INV-04 入库数量为 null / 0 同样被拒绝")
    void stockIn_nullOrZero_rejected() {
        assertEquals("入库数量必须大于0",
            assertThrows(BusinessException.class, () -> controller.stockIn(1L, null, null, null)).getMessage());
        assertEquals("入库数量必须大于0",
            assertThrows(BusinessException.class, () -> controller.stockIn(1L, 0, null, null)).getMessage());
    }

    @Test
    @DisplayName("INV-BUG-04 FIXED: 库存记录不存在时直接拒绝，不写脏流水")
    void stockIn_inventoryNotFound_rejected() {
        when(inventoryService.getById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.stockIn(999L, 5, null, null));

        assertEquals("库存记录不存在", ex.getMessage());
        verify(stockRecordService, never()).save(any(StockRecord.class));
    }

    @Test
    @DisplayName("TC-INV-05 入库影响 0 行时抛出「请刷新后重试」，且不写流水")
    void stockIn_updateAffectsZero_throws() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.stockIn(1L, 5, null, null));

        assertEquals("入库失败，请刷新后重试", ex.getMessage());
        verify(stockRecordService, never()).save(any(StockRecord.class));
    }

    // ---------------- 出库 ----------------

    @Test
    @DisplayName("TC-INV-06 正常出库：库存 10 - 4 = 6，并写 OUT 流水")
    void stockOut_normal() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(true);

        R<Void> result = controller.stockOut(1L, 4, "领用");

        assertTrue(result.isSuccess());
        String sqlSetForOut = captureUpdate().getSqlSet().replace(" ", ""); assertTrue(sqlSetForOut.contains("quantity=quantity-4"), "出库应做相对自减: " + sqlSetForOut);

        ArgumentCaptor<StockRecord> recordCaptor = ArgumentCaptor.forClass(StockRecord.class);
        verify(stockRecordService).save(recordCaptor.capture());
        assertEquals("OUT", recordCaptor.getValue().getType());
    }

    @Test
    @DisplayName("TC-INV-07 出库刚好等于库存允许，剩 0")
    void stockOut_exactlyAll() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(true);

        controller.stockOut(1L, 10, null);

        assertTrue(captureUpdate().getSqlSet().replace(" ", "").contains("quantity=quantity-10"));
    }

    @Test
    @DisplayName("INV-BUG-06 FIXED: 出库并发被条件更新挡住（影响 0 行抛异常）")
    void stockOut_conditionalUpdateAffectsZero_throws() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(false);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.stockOut(1L, 4, null));

        assertEquals("出库失败，库存已被变更，请刷新后重试", ex.getMessage());
        verify(stockRecordService, never()).save(any(StockRecord.class));
    }

    @Test
    @DisplayName("TC-INV-08 出库 SQL 带 quantity >= 数量 的前置条件")
    void stockOut_sqlHasQuantityGuard() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(true);

        controller.stockOut(1L, 4, null);

        String where = captureUpdate().getSqlSegment();
        assertTrue(where.contains("quantity"), "出库缺少库存量前置条件: " + where);
    }

    /**
     * INV-04 回归：入库与出库的 SET 都必须是相对增减（quantity = quantity ± n），
     * 写成绝对值覆盖在并发下会互相覆盖。
     */
    @Test
    @DisplayName("INV-04 FIXED: 入库 SET 为相对自增，不是绝对值覆盖")
    void stockIn_usesRelativeSet() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(true);

        controller.stockIn(1L, 5, null, null);

        String sqlSet = captureUpdate().getSqlSet();
        assertTrue(sqlSet.replace(" ", "").contains("quantity=quantity+5"),
            "入库必须用相对自增，实际 SET: " + sqlSet);
    }

    @Test
    @DisplayName("TC-INV-09 流水写入异常向上抛出（事务应回滚，不能半成功）")
    void stockIn_recordSaveFails_propagates() {
        when(inventoryService.getById(1L)).thenReturn(inventory(10));
        when(inventoryService.update(isNull(), any(Wrapper.class))).thenReturn(true);
        when(stockRecordService.save(any(StockRecord.class))).thenThrow(new RuntimeException("DB 写入失败"));

        assertThrows(RuntimeException.class, () -> controller.stockIn(1L, 5, null, null));
    }
}
