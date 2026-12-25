package org.dromara.biz.report.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.dromara.biz.common.result.R;

import org.dromara.biz.common.scope.DeptStoreScope;

import org.dromara.biz.inventory.entity.Inventory;

import org.dromara.biz.inventory.entity.StockIn;

import org.dromara.biz.inventory.entity.StockOut;

import org.dromara.biz.inventory.entity.Warehouse;

import org.dromara.biz.inventory.mapper.InventoryMapper;

import org.dromara.biz.inventory.mapper.StockInMapper;

import org.dromara.biz.inventory.mapper.StockOutMapper;

import org.dromara.biz.inventory.mapper.WarehouseMapper;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;



import java.math.BigDecimal;

import java.time.LocalDate;

import java.time.LocalDateTime;

import java.time.LocalTime;

import java.util.*;

import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;



@Tag(name = "库存报表")

@RestController

@RequestMapping("/report/inventory")

@RequiredArgsConstructor

public class InventoryReportController {



    private final InventoryMapper inventoryMapper;

    private final StockInMapper stockInMapper;

    private final StockOutMapper stockOutMapper;

    private final WarehouseMapper warehouseMapper;

    private final DeptStoreScope deptStoreScope;



    @Operation(summary = "库存总览")

    @SaCheckPermission("biz:report:inventory:query")

    @GetMapping("/overview")

    public R<Map<String, Object>> overview() {

        Map<String, Object> result = new HashMap<>();

        LambdaQueryWrapper<Warehouse> whWrapper = new LambdaQueryWrapper<>();

        deptStoreScope.applyScope(whWrapper, Warehouse::getStoreId);

        List<Warehouse> warehouses = warehouseMapper.selectList(whWrapper);

        Map<Long, String> whMap = warehouses.stream()

                .collect(Collectors.toMap(Warehouse::getId, Warehouse::getWarehouseName, (a, b) -> a));

        List<Long> whIds = warehouses.stream().map(Warehouse::getId).collect(Collectors.toList());



        LambdaQueryWrapper<Inventory> invWrapper = new LambdaQueryWrapper<>();

        if (whIds.isEmpty()) {

            invWrapper.apply("1 = 0");

        } else {

            invWrapper.in(Inventory::getWarehouseId, whIds);

        }

        List<Inventory> inventories = inventoryMapper.selectList(invWrapper);

        long totalSku = inventories.stream().map(Inventory::getProductId).distinct().count();

        long totalQty = inventories.stream().mapToLong(i -> i.getQuantity() != null ? i.getQuantity() : 0).sum();

        BigDecimal totalAmount = inventories.stream()

                .map(i -> {

                    BigDecimal qty = i.getQuantity() != null ? BigDecimal.valueOf(i.getQuantity()) : BigDecimal.ZERO;

                    BigDecimal cost = i.getCostPrice() != null ? i.getCostPrice() : BigDecimal.ZERO;

                    return qty.multiply(cost);

                })

                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long lowStockCount = inventories.stream()

                .filter(i -> i.getWarningQty() != null && i.getQuantity() != null && i.getQuantity() <= i.getWarningQty())

                .count();



        Map<Long, Long> qtyByWarehouse = inventories.stream()

                .filter(i -> i.getWarehouseId() != null)

                .collect(Collectors.groupingBy(Inventory::getWarehouseId, Collectors.summingLong(i -> i.getQuantity() != null ? i.getQuantity() : 0)));



        List<Map<String, Object>> warehouseStats = new ArrayList<>();

        for (Warehouse wh : warehouses) {

            Map<String, Object> m = new HashMap<>();

            m.put("warehouseId", wh.getId());

            m.put("warehouseName", wh.getWarehouseName());

            m.put("quantity", qtyByWarehouse.getOrDefault(wh.getId(), 0L));

            warehouseStats.add(m);

        }



        result.put("totalSku", totalSku);

        result.put("totalQty", totalQty);

        result.put("totalAmount", totalAmount);

        result.put("lowStockCount", lowStockCount);

        result.put("categoryStats", warehouseStats);

        return R.ok(result);

    }



    @Operation(summary = "低库存预警")

    @SaCheckPermission("biz:report:inventory:query")

    @GetMapping("/low-stock")

    public R<List<Map<String, Object>>> lowStock() {

        LambdaQueryWrapper<Warehouse> whWrapper = new LambdaQueryWrapper<>();

        deptStoreScope.applyScope(whWrapper, Warehouse::getStoreId);

        List<Warehouse> warehouses = warehouseMapper.selectList(whWrapper);

        Map<Long, String> whMap = warehouses.stream().collect(Collectors.toMap(Warehouse::getId, Warehouse::getWarehouseName, (a, b) -> a));

        List<Long> whIds = warehouses.stream().map(Warehouse::getId).collect(Collectors.toList());



        LambdaQueryWrapper<Inventory> lowStockWrapper = new LambdaQueryWrapper<>();

        lowStockWrapper.isNotNull(Inventory::getWarningQty)

            .isNotNull(Inventory::getQuantity)

            .apply("quantity <= warning_qty");

        if (whIds.isEmpty()) {

            lowStockWrapper.apply("1 = 0");

        } else {

            lowStockWrapper.in(Inventory::getWarehouseId, whIds);

        }

        List<Inventory> inventories = inventoryMapper.selectList(lowStockWrapper);



        List<Map<String, Object>> result = new ArrayList<>();

        for (Inventory inv : inventories) {

            if (inv.getWarningQty() != null && inv.getQuantity() != null && inv.getQuantity() <= inv.getWarningQty()) {

                Map<String, Object> m = new HashMap<>();

                m.put("id", inv.getId());

                m.put("productId", inv.getProductId());

                m.put("skuId", inv.getSkuId());

                m.put("warehouseId", inv.getWarehouseId());

                m.put("warehouseName", whMap.getOrDefault(inv.getWarehouseId(), "未知"));

                m.put("quantity", inv.getQuantity());

                m.put("warnQty", inv.getWarningQty());

                m.put("costPrice", inv.getCostPrice());

                result.add(m);

            }

        }

        result.sort((a, b) -> Integer.compare((Integer) a.get("quantity"), (Integer) b.get("quantity")));

        return R.ok(result);

    }



    @Operation(summary = "进销存报表")

    @SaCheckPermission("biz:report:inventory:query")

    @GetMapping("/flow")

    public R<Map<String, Object>> flow(

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate,

            @RequestParam(required = false) Long warehouseId) {



        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(29);

        LocalDate end = endDate != null ? endDate : LocalDate.now();

        LocalDateTime startTime = start.atStartOfDay();

        LocalDateTime endTime = end.atTime(LocalTime.MAX);



        LambdaQueryWrapper<StockIn> inWrapper = new LambdaQueryWrapper<>();

        inWrapper.ge(StockIn::getCreatedAt, startTime).le(StockIn::getCreatedAt, endTime);

        if (warehouseId != null) {

            inWrapper.eq(StockIn::getWarehouseId, warehouseId);

        } else {

            deptStoreScope.applyScopeViaParent(inWrapper, "warehouse", "stock_in.warehouse_id");

        }



        LambdaQueryWrapper<StockOut> outWrapper = new LambdaQueryWrapper<>();

        outWrapper.ge(StockOut::getCreatedAt, startTime).le(StockOut::getCreatedAt, endTime);

        if (warehouseId != null) {

            outWrapper.eq(StockOut::getWarehouseId, warehouseId);

        } else {

            deptStoreScope.applyScopeViaParent(outWrapper, "warehouse", "stock_out.warehouse_id");

        }

        long stockInCount = stockInMapper.selectCount(inWrapper);
        BigDecimal stockInAmount = stockInMapper.selectSum(inWrapper, "total_amount");
        long stockInQty = stockInMapper.selectSum(inWrapper, "quantity").longValue();

        long stockOutCount = stockOutMapper.selectCount(outWrapper);
        BigDecimal stockOutAmount = stockOutMapper.selectSum(outWrapper, "total_amount");
        long stockOutQty = stockOutMapper.selectSum(outWrapper, "quantity").longValue();

        Map<String, Object> result = new HashMap<>();
        result.put("stockInCount", stockInCount);
        result.put("stockInAmount", stockInAmount);
        result.put("stockInQty", stockInQty);
        result.put("stockOutCount", stockOutCount);
        result.put("stockOutAmount", stockOutAmount);
        result.put("stockOutQty", stockOutQty);
        return R.ok(result);

    }

}
