package org.dromara.biz.common.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.dromara.biz.common.entity.SysStore;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.service.SysStoreService;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "店铺管理")
@RestController
@RequestMapping("/system/store")
@RequiredArgsConstructor
public class StoreController {

    private final SysStoreService storeService;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "店铺分页查询")
    @SaCheckPermission("system:store:query")
    @GetMapping("/page")
    public R<PageResult<SysStore>> page(PageQuery pageQuery,
                                        @RequestParam(required = false) Integer status,
                                        @RequestParam(required = false) String storeName) {
        LambdaQueryWrapper<SysStore> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(SysStore::getStatus, status);
        if (storeName != null && !storeName.isBlank()) wrapper.like(SysStore::getStoreName, storeName);
        deptStoreScope.applyScope(wrapper, SysStore::getId);
        wrapper.orderByDesc(SysStore::getCreatedAt);
        Page<SysStore> result = storeService.page(pageQuery.build(), wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "店铺列表")
    @SaCheckPermission("system:store:query")
    @GetMapping("/list")
    public R<List<SysStore>> list(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<SysStore> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(SysStore::getStatus, status);
        deptStoreScope.applyScope(wrapper, SysStore::getId);
        wrapper.orderByDesc(SysStore::getCreatedAt);
        return R.ok(storeService.list(wrapper));
    }

    @Operation(summary = "店铺详情")
    @SaCheckPermission("system:store:query")
    @GetMapping("/{id}")
    public R<SysStore> detail(@PathVariable Long id) {
        SysStore store = storeService.getById(id);
        if (store == null) throw new BusinessException("店铺不存在");
        deptStoreScope.requireOwned(store.getId(), "该店铺");
        return R.ok(store);
    }

    @Operation(summary = "新增店铺")
    @SaCheckPermission("system:store:add")
    @PostMapping
    public R<Void> add(@Validated @RequestBody SysStore store) {
        if (store.getId() != null) store.setId(null);
        if (store.getStoreCode() == null || store.getStoreCode().isBlank()) {
            throw new BusinessException("店铺编码不能为空");
        }
        if (store.getStoreName() == null || store.getStoreName().isBlank()) {
            throw new BusinessException("店铺名称不能为空");
        }
        storeService.save(store);
        return R.ok();
    }

    @Operation(summary = "修改店铺")
    @SaCheckPermission("system:store:edit")
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SysStore store) {
        if (store.getId() == null) throw new BusinessException("店铺ID不能为空");
        SysStore exists = storeService.getById(store.getId());
        if (exists == null) throw new BusinessException("店铺不存在");
        deptStoreScope.requireOwned(exists.getId(), "该店铺");
        storeService.updateById(store);
        return R.ok();
    }

    @Operation(summary = "删除店铺")
    @SaCheckPermission("system:store:remove")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        SysStore exists = storeService.getById(id);
        if (exists == null) throw new BusinessException("店铺不存在");
        if (exists.getIsMain() != null && exists.getIsMain() == 1) {
            throw new BusinessException("主店铺不允许删除");
        }
        deptStoreScope.requireOwned(exists.getId(), "该店铺");
        storeService.removeById(id);
        return R.ok();
    }

    @Operation(summary = "修改店铺状态")
    @SaCheckPermission("system:store:edit")
    @PutMapping("/{id}/status")
    public R<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        SysStore exists = storeService.getById(id);
        if (exists == null) throw new BusinessException("店铺不存在");
        deptStoreScope.requireOwned(exists.getId(), "该店铺");
        SysStore update = new SysStore();
        update.setId(id);
        update.setStatus(status);
        storeService.updateById(update);
        return R.ok();
    }
}
