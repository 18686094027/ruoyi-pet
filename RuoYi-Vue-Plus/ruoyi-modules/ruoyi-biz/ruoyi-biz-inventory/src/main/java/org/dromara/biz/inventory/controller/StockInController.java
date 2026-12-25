package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockIn;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.mapper.StockInMapper;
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
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "入库管理")
@RestController
@RequestMapping("/stock-in")
@RequiredArgsConstructor
public class StockInController {

    private final StockInMapper stockInMapper;
    private final InventoryMapper inventoryMapper;
    private final ProductService productService;
    private final SysUserMapper userMapper;
    private final StoreScope storeScope;

    @Operation(summary = "分页查询入库单")
    @SaCheckPermission("biz:stock-in:query")
    @GetMapping("/page")
    public R<PageResult<StockIn>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Integer inType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        LambdaQueryWrapper<StockIn> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(StockIn::getOrderNo, keyword);
        if (warehouseId != null) wrapper.eq(StockIn::getWarehouseId, warehouseId);
        if (inType != null) wrapper.eq(StockIn::getInType, inType);
        if (status != null) wrapper.eq(StockIn::getStatus, status);
        if (StringUtils.hasText(startDate)) wrapper.ge(StockIn::getCreatedAt, startDate);
        if (StringUtils.hasText(endDate)) wrapper.le(StockIn::getCreatedAt, endDate + " 23:59:59");
        storeScope.applyWarehouseScope(wrapper, StockIn::getWarehouseId);
        wrapper.orderByDesc(StockIn::getCreatedAt);

        Page<StockIn> p = pageQuery.build();
        p.setRecords(stockInMapper.selectList(wrapper));
        p.setTotal(stockInMapper.selectCount(wrapper));
        return R.ok(PageResult.of(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize()));
    }

    @Operation(summary = "入库单详情")
    @SaCheckPermission("biz:stock-in:query")
    @GetMapping("/{id}")
    public R<StockIn> getById(@PathVariable Long id) {
        StockIn stockIn = stockInMapper.selectById(id);
        if (stockIn == null) throw new BusinessException("入库单不存在");
        storeScope.requireOwnedWarehouse(stockIn.getWarehouseId());
        return R.ok(stockIn);
    }

    @Operation(summary = "新增入库单（提交后为待审核，审核通过才增加库存）")
    @SaCheckPermission("biz:stock-in:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> save(@RequestBody StockIn stockIn) {
        storeScope.requireOwnedWarehouse(stockIn.getWarehouseId());
        fillOperatorAndProduct(stockIn);
        if (!StringUtils.hasText(stockIn.getOrderNo())) {
            stockIn.setOrderNo("RK" + System.currentTimeMillis());
        }
        stockIn.setStatus(0);
        stockInMapper.insert(stockIn);
        return R.ok();
    }

    @Operation(summary = "更新入库单（仅待审核可修改）")
    @SaCheckPermission("biz:stock-in:edit")
    @PutMapping
    @Transactional(rollbackFor = Exception.class)
    public R<Void> update(@RequestBody StockIn stockIn) {
        StockIn old = stockInMapper.selectById(stockIn.getId());
        if (old == null) throw new BusinessException("入库单不存在");
        storeScope.requireOwnedWarehouse(old.getWarehouseId());
        if ("transfer".equals(old.getRelationType())) {
            throw new BusinessException("该入库单由仓库调拨自动生成，不允许修改");
        }
        if (old.getStatus() != null && old.getStatus() == 1) {
            throw new BusinessException("已完成的入库单不允许修改");
        }
        if (old.getStatus() != null && old.getStatus() == 2) {
            throw new BusinessException("已驳回的入库单不允许修改");
        }
        fillProductName(stockIn);
        stockIn.setStatus(0);
        stockIn.setOperatorId(null);
        stockIn.setOperatorName(null);
        if (stockIn.getWarehouseId() != null) storeScope.requireOwnedWarehouse(stockIn.getWarehouseId());
        stockInMapper.updateById(stockIn);
        return R.ok();
    }

    @Operation(summary = "审核入库单（通过后自动增加库存）")
    @SaCheckPermission("biz:stock-in:edit")
    @PostMapping("/{id}/approve")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> approve(@PathVariable Long id) {
        StockIn stockIn = stockInMapper.selectById(id);
        if (stockIn == null) throw new BusinessException("入库单不存在");
        storeScope.requireOwnedWarehouse(stockIn.getWarehouseId());
        if (stockIn.getStatus() == null || stockIn.getStatus() != 0) {
            throw new BusinessException("仅待审核的入库单可以审核");
        }
        if (stockIn.getWarehouseId() == null || stockIn.getProductId() == null) {
            throw new BusinessException("入库单缺少仓库或商品信息，无法审核");
        }
        if (stockIn.getQuantity() == null || stockIn.getQuantity() <= 0) {
            throw new BusinessException("入库数量异常，无法审核");
        }
        addInventory(stockIn);
        stockIn.setStatus(1);
        stockIn.setRemark(appendAuditRemark(stockIn.getRemark(), "审核通过"));
        stockInMapper.updateById(stockIn);
        return R.ok();
    }

    @Operation(summary = "驳回入库单")
    @SaCheckPermission("biz:stock-in:edit")
    @PostMapping("/{id}/reject")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> reject(@PathVariable Long id, @RequestParam(required = false) String reason) {
        StockIn stockIn = stockInMapper.selectById(id);
        if (stockIn == null) throw new BusinessException("入库单不存在");
        storeScope.requireOwnedWarehouse(stockIn.getWarehouseId());
        if (stockIn.getStatus() == null || stockIn.getStatus() != 0) {
            throw new BusinessException("仅待审核的入库单可以驳回");
        }
        stockIn.setStatus(2);
        stockIn.setRemark(appendAuditRemark(stockIn.getRemark(),
                "审核驳回" + (StringUtils.hasText(reason) ? "：" + reason : "")));
        stockInMapper.updateById(stockIn);
        return R.ok();
    }

    @Operation(summary = "删除入库单")
    @SaCheckPermission("biz:stock-in:remove")
    @DeleteMapping("/{id}")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> delete(@PathVariable Long id) {
        StockIn old = stockInMapper.selectById(id);
        if (old == null) throw new BusinessException("入库单不存在");
        storeScope.requireOwnedWarehouse(old.getWarehouseId());
        if ("transfer".equals(old.getRelationType())) {
            throw new BusinessException("该入库单由仓库调拨自动生成，不允许删除");
        }
        if (old.getStatus() != null && old.getStatus() == 1) {
            throw new BusinessException("已完成的入库单不允许删除");
        }
        stockInMapper.deleteById(id);
        return R.ok();
    }

    private void fillProductName(StockIn stockIn) {
        if (stockIn.getProductId() != null) {
            Product product = productService.getById(stockIn.getProductId());
            if (product != null) {
                stockIn.setProductName(product.getProductName());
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

    private void fillOperatorAndProduct(StockIn stockIn) {
        Long userId = SecurityUtils.getUserId();
        stockIn.setOperatorId(userId);
        String operatorName = null;
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();
            }
        }
        stockIn.setOperatorName(operatorName != null ? operatorName : "系统");
        if (stockIn.getProductId() != null) {
            Product product = productService.getById(stockIn.getProductId());
            if (product != null) {
                stockIn.setProductName(product.getProductName());
            }
        }
    }

    private void addInventory(StockIn stockIn) {
        int qty = stockIn.getQuantity();
        Inventory inv = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getWarehouseId, stockIn.getWarehouseId())
                .eq(Inventory::getProductId, stockIn.getProductId())
                .last("limit 1"));
        if (inv == null) {
            inv = new Inventory();
            inv.setWarehouseId(stockIn.getWarehouseId());
            inv.setProductId(stockIn.getProductId());
            inv.setSkuId(stockIn.getSkuId());
            inv.setQuantity(qty);
            inv.setWarningQty(10);
            inv.setCostPrice(stockIn.getUnitPrice() != null ? stockIn.getUnitPrice() : BigDecimal.ZERO);
            inventoryMapper.insert(inv);
        } else {
            int newQty = (inv.getQuantity() == null ? 0 : inv.getQuantity()) + qty;
            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<Inventory> uw =
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
            uw.eq(Inventory::getId, inv.getId()).set(Inventory::getQuantity, newQty);
            if (stockIn.getUnitPrice() != null) uw.set(Inventory::getCostPrice, stockIn.getUnitPrice());
            inventoryMapper.update(null, uw);
        }
    }
}
