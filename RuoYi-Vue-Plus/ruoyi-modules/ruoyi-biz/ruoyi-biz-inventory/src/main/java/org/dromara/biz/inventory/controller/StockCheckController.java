package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockCheck;
import org.dromara.biz.inventory.entity.StockCheckDetail;
import org.dromara.biz.inventory.entity.Warehouse;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.mapper.StockCheckDetailMapper;
import org.dromara.biz.inventory.mapper.StockCheckMapper;
import org.dromara.biz.inventory.mapper.WarehouseMapper;
import org.dromara.biz.inventory.support.StoreScope;
import org.dromara.biz.product.entity.Product;
import org.dromara.biz.product.service.ProductService;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "库存盘点")
@RestController
@RequestMapping("/stock-check")
@RequiredArgsConstructor
public class StockCheckController {

    private final StockCheckMapper checkMapper;
    private final StockCheckDetailMapper detailMapper;
    private final InventoryMapper inventoryMapper;
    private final WarehouseMapper warehouseMapper;
    private final ProductService productService;
    private final SysUserMapper userMapper;
    private final StoreScope storeScope;

    @Operation(summary = "盘点单分页查询")
    @SaCheckPermission("biz:stock-check:query")
    @GetMapping("/page")
    public R<PageResult<StockCheck>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long warehouseId) {

        Page<StockCheck> page = pageQuery.build();
        LambdaQueryWrapper<StockCheck> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(StockCheck::getCheckNo, keyword);
        if (status != null) wrapper.eq(StockCheck::getStatus, status);
        if (warehouseId != null) wrapper.eq(StockCheck::getWarehouseId, warehouseId);
        storeScope.applyWarehouseScope(wrapper, StockCheck::getWarehouseId);
        wrapper.orderByDesc(StockCheck::getCreatedAt);

        Page<StockCheck> result = checkMapper.selectPage(page, wrapper);
        fillWarehouseName(result.getRecords());
        fillOperatorName(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "新增盘点单(初始化)")
    @SaCheckPermission("biz:stock-check:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<String> save(@RequestBody StockCheck check) {
        if (check.getWarehouseId() == null) throw new BusinessException("请选择盘点仓库");
        Warehouse warehouse = storeScope.requireOwnedWarehouse(check.getWarehouseId());
        if (warehouse == null) throw new BusinessException("仓库不存在，请重新选择");

        List<Inventory> inventories = inventoryMapper.selectList(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getWarehouseId, check.getWarehouseId()));
        if (inventories.isEmpty()) throw new BusinessException("该仓库暂无库存商品，请先入库后再发起盘点");

        if (!StringUtils.hasText(check.getCheckNo())) {
            check.setCheckNo("PD" + System.currentTimeMillis());
        }
        if (check.getStatus() == null) check.setStatus(0);
        if (check.getCheckDate() == null) check.setCheckDate(LocalDate.now());
        if (check.getCheckType() == null) check.setCheckType(1);
        if (check.getStoreId() == null) check.setStoreId(warehouse.getStoreId());
        fillOperator(check);
        check.setTotalItems(inventories.size());
        check.setActualItems(0);
        check.setProfitCount(0);
        check.setLossCount(0);
        check.setProfitAmount(BigDecimal.ZERO);
        check.setLossAmount(BigDecimal.ZERO);
        checkMapper.insert(check);

        Set<Long> productIds = inventories.stream()
                .map(Inventory::getProductId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> productNameMap = loadProductNames(productIds);
        for (Inventory inv : inventories) {
            int qty = inv.getQuantity() == null ? 0 : inv.getQuantity();
            StockCheckDetail detail = new StockCheckDetail();
            detail.setCheckId(check.getId());
            detail.setProductId(inv.getProductId());
            detail.setProductName(productNameMap.get(inv.getProductId()));
            detail.setSkuId(inv.getSkuId());
            detail.setSystemQty(qty);
            detail.setActualQty(qty);
            detail.setDiffQty(0);
            detail.setCostPrice(inv.getCostPrice());
            detail.setDiffAmount(BigDecimal.ZERO);
            detailMapper.insert(detail);
        }
        return R.ok(check.getCheckNo());
    }

    @Operation(summary = "更新盘点单(主表)")
    @SaCheckPermission("biz:stock-check:edit")
    @PutMapping
    public R<Void> update(@RequestBody StockCheck check) {
        if (check.getId() == null) throw new BusinessException("盘点单ID不能为空");
        StockCheck exists = checkMapper.selectById(check.getId());
        if (exists == null) throw new BusinessException("盘点单不存在");
        storeScope.requireOwnedWarehouse(exists.getWarehouseId());
        if (exists.getStatus() != null && exists.getStatus() != 0) {
            throw new BusinessException("盘点单已确认或已取消，无法修改");
        }
        check.setCheckNo(exists.getCheckNo());
        check.setStatus(exists.getStatus());
        check.setOperatorId(exists.getOperatorId());
        check.setOperatorName(exists.getOperatorName());
        check.setTotalItems(exists.getTotalItems());
        check.setActualItems(exists.getActualItems());
        check.setProfitCount(exists.getProfitCount());
        check.setLossCount(exists.getLossCount());
        check.setProfitAmount(exists.getProfitAmount());
        check.setLossAmount(exists.getLossAmount());
        if (check.getWarehouseId() == null) check.setWarehouseId(exists.getWarehouseId());
        if (check.getStoreId() == null) check.setStoreId(exists.getStoreId());
        checkMapper.updateById(check);
        return R.ok();
    }

    @Operation(summary = "盘点明细列表")
    @SaCheckPermission("biz:stock-check:query")
    @GetMapping("/{id}/details")
    public R<List<StockCheckDetail>> details(@PathVariable Long id) {
        StockCheck check = checkMapper.selectById(id);
        if (check == null) throw new BusinessException("盘点单不存在");
        storeScope.requireOwnedWarehouse(check.getWarehouseId());
        List<StockCheckDetail> details = detailMapper.selectList(new LambdaQueryWrapper<StockCheckDetail>()
                .eq(StockCheckDetail::getCheckId, id));
        Set<Long> missingNameIds = details.stream()
                .filter(d -> !StringUtils.hasText(d.getProductName()) && d.getProductId() != null)
                .map(StockCheckDetail::getProductId)
                .collect(Collectors.toSet());
        if (!missingNameIds.isEmpty()) {
            Map<Long, String> names = loadProductNames(missingNameIds);
            details.forEach(d -> {
                if (!StringUtils.hasText(d.getProductName())) {
                    d.setProductName(names.get(d.getProductId()));
                }
            });
        }
        return R.ok(details);
    }

    @Operation(summary = "更新盘点明细(录入实际数量)")
    @SaCheckPermission("biz:stock-check:edit")
    @PutMapping("/detail")
    public R<Void> updateDetail(@RequestBody StockCheckDetail detail) {
        if (detail.getId() == null) throw new BusinessException("盘点明细ID不能为空");
        StockCheckDetail old = detailMapper.selectById(detail.getId());
        if (old == null) throw new BusinessException("盘点明细不存在");
        StockCheck check = checkMapper.selectById(old.getCheckId());
        if (check == null) throw new BusinessException("盘点单不存在");
        storeScope.requireOwnedWarehouse(check.getWarehouseId());
        if (check.getStatus() != null && check.getStatus() != 0) {
            throw new BusinessException("盘点单已确认或已取消，无法修改实际数量");
        }

        int systemQty = old.getSystemQty() == null ? 0 : old.getSystemQty();
        int actualQty = detail.getActualQty() == null ? systemQty : detail.getActualQty();
        if (actualQty < 0) throw new BusinessException("实际数量不能为负数");
        BigDecimal costPrice = detail.getCostPrice() != null ? detail.getCostPrice() : old.getCostPrice();
        int diffQty = actualQty - systemQty;

        detail.setCheckId(old.getCheckId());
        detail.setProductId(old.getProductId());
        detail.setProductName(StringUtils.hasText(detail.getProductName())
                ? detail.getProductName() : old.getProductName());
        detail.setSystemQty(systemQty);
        detail.setActualQty(actualQty);
        detail.setDiffQty(diffQty);
        detail.setCostPrice(costPrice);
        detail.setDiffAmount(costPrice != null ? costPrice.multiply(BigDecimal.valueOf(diffQty)) : BigDecimal.ZERO);
        detailMapper.updateById(detail);
        return R.ok();
    }

    @Operation(summary = "确认盘点完成(更新库存)")
    @SaCheckPermission("biz:stock-check:confirm")
    @PostMapping("/{id}/confirm")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> confirm(@PathVariable Long id) {
        StockCheck check = checkMapper.selectById(id);
        if (check == null) throw new BusinessException("盘点单不存在");
        if (check.getStatus() != null && check.getStatus() != 0) throw new BusinessException("该盘点单已确认或已取消");
        if (check.getWarehouseId() == null) throw new BusinessException("盘点单未关联仓库");
        storeScope.requireOwnedWarehouse(check.getWarehouseId());

        List<StockCheckDetail> details = detailMapper.selectList(
                new LambdaQueryWrapper<StockCheckDetail>().eq(StockCheckDetail::getCheckId, id));
        if (details.isEmpty()) throw new BusinessException("盘点单暂无明细，无法确认");

        int profitCount = 0, lossCount = 0, counted = 0;
        BigDecimal profitAmount = BigDecimal.ZERO, lossAmount = BigDecimal.ZERO;

        for (StockCheckDetail d : details) {
            if (d.getActualQty() == null) continue;
            counted++;
            int systemQty = d.getSystemQty() == null ? 0 : d.getSystemQty();
            int diffQty = d.getActualQty() - systemQty;
            BigDecimal diffAmount = d.getDiffAmount() != null ? d.getDiffAmount()
                    : (d.getCostPrice() != null ? d.getCostPrice().multiply(BigDecimal.valueOf(diffQty)) : BigDecimal.ZERO);

            if (diffQty > 0) {
                profitCount++;
                profitAmount = profitAmount.add(diffAmount);
            } else if (diffQty < 0) {
                lossCount++;
                lossAmount = lossAmount.add(diffAmount.abs());
            } else {
                continue;
            }

            Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getWarehouseId, check.getWarehouseId())
                    .eq(Inventory::getProductId, d.getProductId())
                    .eq(d.getSkuId() != null, Inventory::getSkuId, d.getSkuId())
                    .last("limit 1"));
            if (inv != null) {
                inv.setQuantity(d.getActualQty());
                inventoryMapper.updateById(inv);
            } else if (d.getActualQty() > 0) {
                Inventory created = new Inventory();
                created.setWarehouseId(check.getWarehouseId());
                created.setProductId(d.getProductId());
                created.setSkuId(d.getSkuId());
                created.setQuantity(d.getActualQty());
                created.setWarningQty(10);
                created.setCostPrice(d.getCostPrice() != null ? d.getCostPrice() : BigDecimal.ZERO);
                inventoryMapper.insert(created);
            }

            d.setDiffQty(diffQty);
            d.setDiffAmount(diffAmount);
            detailMapper.updateById(d);
        }

        check.setProfitCount(profitCount);
        check.setLossCount(lossCount);
        check.setProfitAmount(profitAmount);
        check.setLossAmount(lossAmount);
        check.setActualItems(counted);
        check.setStatus(1);
        checkMapper.updateById(check);
        return R.ok();
    }

    @Operation(summary = "取消盘点")
    @SaCheckPermission("biz:stock-check:cancel")
    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        StockCheck check = checkMapper.selectById(id);
        if (check == null) throw new BusinessException("盘点单不存在");
        if (check.getStatus() != null && check.getStatus() != 0) throw new BusinessException("仅盘点中的单据可取消");
        storeScope.requireOwnedWarehouse(check.getWarehouseId());
        check.setStatus(2);
        checkMapper.updateById(check);
        return R.ok();
    }

    @Operation(summary = "删除盘点单")
    @SaCheckPermission("biz:stock-check:remove")
    @DeleteMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@PathVariable Long id) {
        StockCheck check = checkMapper.selectById(id);
        if (check == null) throw new BusinessException("盘点单不存在");
        if (check.getStatus() != null && check.getStatus() == 1) throw new BusinessException("已完成的盘点单不可删除");
        storeScope.requireOwnedWarehouse(check.getWarehouseId());
        checkMapper.deleteById(id);
        detailMapper.delete(new LambdaQueryWrapper<StockCheckDetail>().eq(StockCheckDetail::getCheckId, id));
        return R.ok();
    }

    private void fillOperator(StockCheck check) {
        Long userId = SecurityUtils.getUserId();
        check.setOperatorId(userId);
        String operatorName = null;
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();
            }
        }
        check.setOperatorName(operatorName != null ? operatorName : "系统");
    }

    private void fillWarehouseName(List<StockCheck> records) {
        if (records == null || records.isEmpty()) return;
        Set<Long> warehouseIds = records.stream()
                .map(StockCheck::getWarehouseId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (warehouseIds.isEmpty()) return;
        Map<Long, String> nameMap = warehouseMapper.selectList(new LambdaQueryWrapper<Warehouse>()
                        .in(Warehouse::getId, warehouseIds))
                .stream()
                .collect(Collectors.toMap(Warehouse::getId,
                        w -> StringUtils.hasText(w.getWarehouseName()) ? w.getWarehouseName() : "未知仓库",
                        (a, b) -> a));
        records.forEach(r -> r.setWarehouseName(nameMap.getOrDefault(r.getWarehouseId(), "未知仓库")));
    }

    private void fillOperatorName(List<StockCheck> records) {
        if (records == null || records.isEmpty()) return;
        Set<Long> userIds = records.stream()
                .filter(r -> !StringUtils.hasText(r.getOperatorName()) && r.getOperatorId() != null)
                .map(StockCheck::getOperatorId)
                .collect(Collectors.toSet());
        Map<Long, String> nameMap = Collections.emptyMap();
        if (!userIds.isEmpty()) {
            nameMap = userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(SysUser::getUserId,
                            u -> StringUtils.hasText(u.getNickName()) ? u.getNickName() : u.getUserName(),
                            (a, b) -> a));
        }
        Map<Long, String> finalNameMap = nameMap;
        records.forEach(r -> {
            if (!StringUtils.hasText(r.getOperatorName())) {
                r.setOperatorName(r.getOperatorId() == null
                        ? "系统" : finalNameMap.getOrDefault(r.getOperatorId(), "系统"));
            }
        });
    }

    private Map<Long, String> loadProductNames(Set<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) return Collections.emptyMap();
        return productService.listByIds(productIds).stream()
                .filter(p -> p.getId() != null)
                .collect(Collectors.toMap(Product::getId,
                        p -> StringUtils.hasText(p.getProductName()) ? p.getProductName() : "未知商品",
                        (a, b) -> a));
    }
}
