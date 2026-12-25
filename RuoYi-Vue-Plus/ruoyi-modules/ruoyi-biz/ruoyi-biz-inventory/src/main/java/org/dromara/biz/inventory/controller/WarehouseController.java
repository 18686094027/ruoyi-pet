package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.inventory.entity.Warehouse;
import org.dromara.biz.inventory.mapper.WarehouseMapper;
import org.dromara.biz.inventory.support.StoreScope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import cn.dev33.satoken.annotation.SaCheckPermission;

import java.util.List;

@Tag(name = "仓库管理")
@RestController
@RequestMapping("/warehouse")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseMapper warehouseMapper;
    private final StoreScope storeScope;

    @Operation(summary = "分页查询仓库")
    @SaCheckPermission("biz:warehouse:query")
    @GetMapping("/page")
    public R<PageResult<Warehouse>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long storeId,
            @RequestParam(required = false) Integer status) {

        Page<Warehouse> page = pageQuery.build();
        LambdaQueryWrapper<Warehouse> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Warehouse::getWarehouseName, keyword)
                    .or().like(Warehouse::getWarehouseCode, keyword));
        }
        if (status != null) wrapper.eq(Warehouse::getStatus, status);
        applyStoreScope(wrapper, storeId);
        wrapper.orderByDesc(Warehouse::getIsDefault).orderByAsc(Warehouse::getWarehouseCode);

        Page<Warehouse> result = pageQuery.build();
        result.setRecords(warehouseMapper.selectList(wrapper));
        result.setTotal(warehouseMapper.selectCount(wrapper));
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "仓库列表（下拉选择）")
    @SaCheckPermission("biz:warehouse:query")
    @GetMapping("/list")
    public R<java.util.List<Warehouse>> list() {
        LambdaQueryWrapper<Warehouse> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Warehouse::getStatus, 1);
        applyStoreScope(wrapper, null);
        wrapper.orderByDesc(Warehouse::getIsDefault).orderByAsc(Warehouse::getWarehouseCode);
        return R.ok(warehouseMapper.selectList(wrapper));
    }

    @Operation(summary = "当前用户部门范围")
    @SaCheckPermission("biz:warehouse:query")
    @GetMapping("/scope")
    public R<java.util.Map<String, Object>> scope() {
        java.util.Map<String, Object> data = new java.util.HashMap<>();
        data.put("hqLevel", storeScope.hqLevel());
        data.put("deptId", storeScope.currentDeptId());
        data.put("depts", storeScope.deptOptions());
        return R.ok(data);
    }

    @Operation(summary = "仓库详情")
    @SaCheckPermission("biz:warehouse:query")
    @GetMapping("/{id}")
    public R<Warehouse> getById(@PathVariable Long id) {
        return R.ok(storeScope.requireOwnedWarehouse(id));
    }

    @Operation(summary = "新增仓库")
    @SaCheckPermission("biz:warehouse:add")
    @PostMapping
    public R<Void> save(@RequestBody Warehouse warehouse) {
        if (!storeScope.hqLevel()) {
            Long deptId = storeScope.currentDeptId();
            if (deptId == null) throw new BusinessException("当前账号未绑定部门，无法创建仓库");
            warehouse.setStoreId(deptId);
        }
        warehouseMapper.insert(warehouse);
        return R.ok();
    }

    @Operation(summary = "更新仓库")
    @SaCheckPermission("biz:warehouse:edit")
    @PutMapping
    public R<Void> update(@RequestBody Warehouse warehouse) {
        if (warehouse.getId() == null) throw new BusinessException("仓库ID不能为空");
        Warehouse old = storeScope.requireOwnedWarehouse(warehouse.getId());
        if (!storeScope.hqLevel()) {
            warehouse.setStoreId(old.getStoreId());
        }
        warehouseMapper.updateById(warehouse);
        return R.ok();
    }

    @Operation(summary = "删除仓库")
    @SaCheckPermission("biz:warehouse:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        storeScope.requireOwnedWarehouse(id);
        warehouseMapper.deleteById(id);
        return R.ok();
    }

    private void applyStoreScope(LambdaQueryWrapper<Warehouse> wrapper, Long storeId) {
        List<Long> deptIds = storeScope.visibleDeptIds();
        if (deptIds != null) {
            if (deptIds.isEmpty()) {
                wrapper.apply("1 = 0");
                return;
            }
            wrapper.in(Warehouse::getStoreId, deptIds);
        }
        if (storeId != null) wrapper.eq(Warehouse::getStoreId, storeId);
    }
}
