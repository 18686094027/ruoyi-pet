package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockOut;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.mapper.StockOutMapper;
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
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "出库管理")
@RestController
@RequestMapping("/stock-out")
@RequiredArgsConstructor
public class StockOutController {

    private final StockOutMapper stockOutMapper;
    private final InventoryMapper inventoryMapper;
    private final ProductService productService;
    private final SysUserMapper userMapper;
    private final StoreScope storeScope;

    @Operation(summary = "分页查询出库单")
    @SaCheckPermission("biz:stock-out:query")
    @GetMapping("/page")
    public R<PageResult<StockOut>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Integer outType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        LambdaQueryWrapper<StockOut> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(StockOut::getOrderNo, keyword);
        if (warehouseId != null) wrapper.eq(StockOut::getWarehouseId, warehouseId);
        if (outType != null) wrapper.eq(StockOut::getOutType, outType);
        if (status != null) wrapper.eq(StockOut::getStatus, status);
        if (StringUtils.hasText(startDate)) wrapper.ge(StockOut::getCreatedAt, startDate);
        if (StringUtils.hasText(endDate)) wrapper.le(StockOut::getCreatedAt, endDate + " 23:59:59");
        storeScope.applyWarehouseScope(wrapper, StockOut::getWarehouseId);
        wrapper.orderByDesc(StockOut::getCreatedAt);

        Page<StockOut> p = pageQuery.build();
        p.setRecords(stockOutMapper.selectList(wrapper));
        p.setTotal(stockOutMapper.selectCount(wrapper));
        return R.ok(PageResult.of(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize()));
    }

    @Operation(summary = "出库单详情")
    @SaCheckPermission("biz:stock-out:query")
    @GetMapping("/{id}")
    public R<StockOut> getById(@PathVariable Long id) {
        StockOut stockOut = stockOutMapper.selectById(id);
        if (stockOut == null) throw new BusinessException("出库单不存在");
        storeScope.requireOwnedWarehouse(stockOut.getWarehouseId());
        return R.ok(stockOut);
    }

    @Operation(summary = "新增出库单（提交后为待审核，审核通过才扣减库存）")
    @SaCheckPermission("biz:stock-out:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> save(@RequestBody StockOut stockOut) {
        storeScope.requireOwnedWarehouse(stockOut.getWarehouseId());
        fillOperatorAndProduct(stockOut);
        if (!StringUtils.hasText(stockOut.getOrderNo())) {
            stockOut.setOrderNo("CK" + System.currentTimeMillis());
        }
        stockOut.setStatus(0);
        stockOutMapper.insert(stockOut);
        return R.ok();
    }

    @Operation(summary = "更新出库单（仅待审核可修改）")
    @SaCheckPermission("biz:stock-out:edit")
    @PutMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> update(@RequestBody StockOut stockOut) {
        StockOut old = stockOutMapper.selectById(stockOut.getId());
        if (old == null) throw new BusinessException("出库单不存在");
        storeScope.requireOwnedWarehouse(old.getWarehouseId());
        if ("transfer".equals(old.getRelationType())) {
            throw new BusinessException("该出库单由仓库调拨自动生成，不允许修改");
        }
        if (old.getStatus() != null && old.getStatus() == 1) {
            throw new BusinessException("已完成的出库单不允许修改");
        }
        if (old.getStatus() != null && old.getStatus() == 2) {
            throw new BusinessException("已驳回的出库单不允许修改");
        }
        fillProductName(stockOut);
        stockOut.setStatus(0);
        stockOut.setOperatorId(null);
        stockOut.setOperatorName(null);
        if (stockOut.getWarehouseId() != null) storeScope.requireOwnedWarehouse(stockOut.getWarehouseId());
        stockOutMapper.updateById(stockOut);
        return R.ok();
    }

    @Operation(summary = "审核出库单（通过后校验并扣减库存）")
    @SaCheckPermission("biz:stock-out:edit")
    @PostMapping("/{id}/approve")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> approve(@PathVariable Long id) {
        StockOut stockOut = stockOutMapper.selectById(id);
        if (stockOut == null) throw new BusinessException("出库单不存在");
        storeScope.requireOwnedWarehouse(stockOut.getWarehouseId());
        if (stockOut.getStatus() == null || stockOut.getStatus() != 0) {
            throw new BusinessException("仅待审核的出库单可以审核");
        }
        if (stockOut.getWarehouseId() == null || stockOut.getProductId() == null) {
            throw new BusinessException("出库单缺少仓库或商品信息，无法审核");
        }
        if (stockOut.getQuantity() == null || stockOut.getQuantity() <= 0) {
            throw new BusinessException("出库数量异常，无法审核");
        }
        subInventoryWithCheck(stockOut);
        stockOut.setStatus(1);
        stockOut.setRemark(appendAuditRemark(stockOut.getRemark(), "审核通过"));
        stockOutMapper.updateById(stockOut);
        return R.ok();
    }

    @Operation(summary = "驳回出库单")
    @SaCheckPermission("biz:stock-out:edit")
    @PostMapping("/{id}/reject")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> reject(@PathVariable Long id, @RequestParam(required = false) String reason) {
        StockOut stockOut = stockOutMapper.selectById(id);
        if (stockOut == null) throw new BusinessException("出库单不存在");
        storeScope.requireOwnedWarehouse(stockOut.getWarehouseId());
        if (stockOut.getStatus() == null || stockOut.getStatus() != 0) {
            throw new BusinessException("仅待审核的出库单可以驳回");
        }
        stockOut.setStatus(2);
        stockOut.setRemark(appendAuditRemark(stockOut.getRemark(),
                "审核驳回" + (StringUtils.hasText(reason) ? "：" + reason : "")));
        stockOutMapper.updateById(stockOut);
        return R.ok();
    }

    @Operation(summary = "删除出库单")
    @SaCheckPermission("biz:stock-out:remove")
    @DeleteMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@PathVariable Long id) {
        StockOut old = stockOutMapper.selectById(id);
        if (old == null) throw new BusinessException("出库单不存在");
        storeScope.requireOwnedWarehouse(old.getWarehouseId());
        if ("transfer".equals(old.getRelationType())) {
            throw new BusinessException("该出库单由仓库调拨自动生成，不允许删除");
        }
        if (old.getStatus() != null && old.getStatus() == 1) {
            throw new BusinessException("已完成的出库单不允许删除");
        }
        stockOutMapper.deleteById(id);
        return R.ok();
    }

    private void fillProductName(StockOut stockOut) {
        if (stockOut.getProductId() != null) {
            Product product = productService.getById(stockOut.getProductId());
            if (product != null) {
                stockOut.setProductName(product.getProductName());
            }
        }
    }

    private String appendAuditRemark(String remark, String action) {
        String audit = "【" + action + "：" + currentUserName() + " "
                + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "】";
        return StringUtils.hasText(remark) ? remark + " " + audit : audit;
    }

    private String currentUserName() {
        Long userId = SecurityUtils.getUserId();
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                return user.getNickName() != null ? user.getNickName() : user.getUserName();
            }
        }
        return "系统";
    }

    private void fillOperatorAndProduct(StockOut stockOut) {
        Long userId = SecurityUtils.getUserId();
        stockOut.setOperatorId(userId);
        String operatorName = null;
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();
            }
        }
        stockOut.setOperatorName(operatorName != null ? operatorName : "系统");
        if (stockOut.getProductId() != null) {
            Product product = productService.getById(stockOut.getProductId());
            if (product != null) {
                stockOut.setProductName(product.getProductName());
            }
        }
    }

    private void subInventoryWithCheck(StockOut stockOut) {
        int qty = stockOut.getQuantity();
        Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getWarehouseId, stockOut.getWarehouseId())
                .eq(Inventory::getProductId, stockOut.getProductId())
                .last("limit 1"));
        if (inv == null || (inv.getQuantity() == null ? 0 : inv.getQuantity()) < qty) {
            throw new BusinessException("库存不足，商品剩余 " + (inv == null ? 0 : inv.getQuantity()) + " 件，无法出库 " + qty + " 件");
        }
        int affected = inventoryMapper.update(null,
            new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Inventory>()
                .eq(Inventory::getId, inv.getId())
                .ge(Inventory::getQuantity, qty)
                .set(Inventory::getQuantity, (inv.getQuantity() == null ? 0 : inv.getQuantity()) - qty)
        );
        if (affected == 0) throw new BusinessException("出库失败，库存已被变更，请刷新后重试");
    }
}
