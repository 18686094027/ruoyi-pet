package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockRecord;
import org.dromara.biz.inventory.service.InventoryService;
import org.dromara.biz.inventory.service.StockRecordService;
import org.dromara.biz.inventory.support.StoreScope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.dromara.biz.common.exception.BusinessException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "库存管理")
@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {

    private final InventoryService inventoryService;
    private final StockRecordService stockRecordService;
    private final StoreScope storeScope;

    @Operation(summary = "分页查询库存")
    @SaCheckPermission("biz:inventory:query")
    @GetMapping("/page")
    public R<PageResult<Inventory>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long warehouseId) {

        Page<Inventory> page = pageQuery.build();
        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
        if (productId != null) wrapper.eq(Inventory::getProductId, productId);
        if (warehouseId != null) wrapper.eq(Inventory::getWarehouseId, warehouseId);
        storeScope.applyWarehouseScope(wrapper, Inventory::getWarehouseId);
        wrapper.orderByDesc(Inventory::getCreatedAt);

        Page<Inventory> result = inventoryService.page(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "库存预警列表")
    @SaCheckPermission("biz:inventory:query")
    @GetMapping("/warning")
    public R<java.util.List<Inventory>> warningList() {
        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
        wrapper.apply("quantity < warning_qty");
        storeScope.applyWarehouseScope(wrapper, Inventory::getWarehouseId);
        return R.ok(inventoryService.list(wrapper));
    }

    @Operation(summary = "商品列表（下拉选择）")
    @SaCheckPermission("biz:inventory:query")
    @GetMapping("/list")
    public R<java.util.List<Inventory>> list() {
        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
        storeScope.applyWarehouseScope(wrapper, Inventory::getWarehouseId);
        wrapper.orderByDesc(Inventory::getCreatedAt).last("limit 500");
        return R.ok(inventoryService.list(wrapper));
    }

    @Operation(summary = "按商品查各仓库库存（出入库商品选择）")
    @SaCheckPermission("biz:inventory:query")
    @GetMapping("/product-stock")
    public R<java.util.List<Inventory>> productStock(
            @RequestParam Long productId,
            @RequestParam(required = false) Long warehouseId) {

        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Inventory::getProductId, productId);
        if (warehouseId != null) wrapper.eq(Inventory::getWarehouseId, warehouseId);
        storeScope.applyWarehouseScope(wrapper, Inventory::getWarehouseId);
        wrapper.orderByAsc(Inventory::getWarehouseId);
        return R.ok(inventoryService.list(wrapper));
    }

    @Operation(summary = "可出库商品列表（有库存的）")
    @SaCheckPermission("biz:inventory:query")
    @GetMapping("/available-for-out")
    public R<java.util.List<Inventory>> availableForOut(
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long productId) {

        LambdaQueryWrapper<Inventory> wrapper = new LambdaQueryWrapper<>();
        wrapper.gt(Inventory::getQuantity, 0);
        if (warehouseId != null) wrapper.eq(Inventory::getWarehouseId, warehouseId);
        if (productId != null) wrapper.eq(Inventory::getProductId, productId);
        storeScope.applyWarehouseScope(wrapper, Inventory::getWarehouseId);
        wrapper.orderByDesc(Inventory::getQuantity);
        return R.ok(inventoryService.list(wrapper));
    }

    @Operation(summary = "入库")
    @SaCheckPermission("biz:inventory:add")
    @PostMapping("/{id}/stock-in")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> stockIn(@PathVariable Long id,
                           @RequestParam Integer quantity,
                           @RequestParam(required = false) BigDecimal price,
                           @RequestParam(required = false) String remark) {
        if (quantity == null || quantity <= 0) throw new BusinessException("入库数量必须大于0");

        Inventory inv = inventoryService.getById(id);
        if (inv == null) throw new BusinessException("库存记录不存在");
        storeScope.requireOwnedWarehouse(inv.getWarehouseId());

        LambdaUpdateWrapper<Inventory> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(Inventory::getId, id)
                .setIncrBy(Inventory::getQuantity, quantity);
        if (price != null) wrapper.set(Inventory::getCostPrice, price);
        boolean ok = inventoryService.update(null, wrapper);
        if (!ok) throw new BusinessException("入库失败，请刷新后重试");

        StockRecord record = new StockRecord();
        record.setInventoryId(id);
        record.setType(1);
        record.setQuantity(quantity);
        record.setPrice(price);
        record.setRemark(remark);
        stockRecordService.save(record);
        return R.ok();
    }

    @Operation(summary = "出库")
    @SaCheckPermission("biz:inventory:stockOut")
    @PostMapping("/{id}/stock-out")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> stockOut(@PathVariable Long id,
                            @RequestParam Integer quantity,
                            @RequestParam(required = false) String remark) {
        if (quantity == null || quantity <= 0) throw new BusinessException("出库数量必须大于0");

        Inventory inv = inventoryService.getById(id);
        if (inv == null) throw new BusinessException("库存记录不存在");
        storeScope.requireOwnedWarehouse(inv.getWarehouseId());

        boolean ok2 = inventoryService.update(null,
            new LambdaUpdateWrapper<Inventory>()
                .eq(Inventory::getId, id)
                .ge(Inventory::getQuantity, quantity)
                .setDecrBy(Inventory::getQuantity, quantity)
        );
        if (!ok2) {
            Inventory latest = inventoryService.getById(id);
            int remain = latest != null && latest.getQuantity() != null ? latest.getQuantity() : 0;
            if (remain < quantity) {
                throw new BusinessException("库存不足，剩余 " + remain + " 件，无法出库 " + quantity + " 件");
            }
            throw new BusinessException("出库失败，库存已被变更，请刷新后重试");
        }

        StockRecord record = new StockRecord();
        record.setInventoryId(id);
        record.setType(2);
        record.setQuantity(quantity);
        record.setRemark(remark);
        stockRecordService.save(record);
        return R.ok();
    }

    @Operation(summary = "出入库记录")
    @SaCheckPermission("biz:inventory:query")
    @GetMapping("/records")
    public R<PageResult<StockRecord>> records(
            PageQuery pageQuery,
            @RequestParam(required = false) Integer type) {

        Page<StockRecord> page = pageQuery.build();
        LambdaQueryWrapper<StockRecord> wrapper = new LambdaQueryWrapper<>();
        if (type != null) wrapper.eq(StockRecord::getType, type);
        wrapper.orderByDesc(StockRecord::getCreatedAt);

        Page<StockRecord> result = stockRecordService.page(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "库存统计")
    @SaCheckPermission("biz:inventory:query")
    @GetMapping("/stats")
    public R<Map<String, Long>> stats() {
        Map<String, Long> map = new HashMap<>();
        map.put("totalProducts", inventoryService.count());
        map.put("warningCount", inventoryService.count(new LambdaQueryWrapper<Inventory>().apply("quantity < warning_qty")));
        map.put("outOfStock", inventoryService.count(new LambdaQueryWrapper<Inventory>().eq(Inventory::getQuantity, 0)));
        return R.ok(map);
    }

    @Operation(summary = "新增库存")
    @SaCheckPermission("biz:inventory:add")
    @PostMapping
    public R<Void> save(@RequestBody Inventory inventory) {
        inventoryService.save(inventory);
        return R.ok();
    }

    @Operation(summary = "更新库存")
    @SaCheckPermission("biz:inventory:edit")
    @PutMapping
    public R<Void> update(@RequestBody Inventory inventory) {
        inventoryService.updateById(inventory);
        return R.ok();
    }

    @Operation(summary = "删除库存")
    @SaCheckPermission("biz:inventory:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        inventoryService.removeById(id);
        return R.ok();
    }
}
