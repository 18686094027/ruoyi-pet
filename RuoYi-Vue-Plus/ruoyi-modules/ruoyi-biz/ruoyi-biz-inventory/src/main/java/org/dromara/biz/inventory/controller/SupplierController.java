package org.dromara.biz.inventory.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.inventory.entity.Supplier;
import org.dromara.biz.inventory.mapper.SupplierMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "供应商管理")
@RestController
@RequestMapping("/supplier")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierMapper supplierMapper;

    @Operation(summary = "分页查询供应商")
    @SaCheckPermission("biz:supplier:query")
    @GetMapping("/page")
    public R<PageResult<Supplier>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {

        LambdaQueryWrapper<Supplier> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Supplier::getSupplierName, keyword)
                    .or().like(Supplier::getSupplierCode, keyword)
                    .or().like(Supplier::getContact, keyword));
        }
        if (status != null) wrapper.eq(Supplier::getStatus, status);
        wrapper.orderByDesc(Supplier::getStatus).orderByAsc(Supplier::getSupplierCode);

        Page<Supplier> p = pageQuery.build();
        p.setRecords(supplierMapper.selectList(wrapper));
        p.setTotal(supplierMapper.selectCount(wrapper));
        return R.ok(PageResult.of(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize()));
    }

    @Operation(summary = "供应商列表（下拉选择）")
    @SaCheckPermission("biz:supplier:query")
    @GetMapping("/list")
    public R<List<Supplier>> list() {
        return R.ok(supplierMapper.selectList(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getStatus, 1)
                .orderByAsc(Supplier::getSupplierCode)));
    }

    @Operation(summary = "按编码查供应商(扫码枪)")
    @SaCheckPermission("biz:supplier:query")
    @GetMapping("/by-code")
    public R<Supplier> byCode(@RequestParam String code) {
        LambdaQueryWrapper<Supplier> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Supplier::getSupplierCode, code);
        wrapper.last("LIMIT 1");
        return R.ok(supplierMapper.selectOne(wrapper));
    }

    @Operation(summary = "供应商详情")
    @SaCheckPermission("biz:supplier:query")
    @GetMapping("/{id}")
    public R<Supplier> getById(@PathVariable Long id) {
        return R.ok(supplierMapper.selectById(id));
    }

    @Operation(summary = "新增供应商")
    @SaCheckPermission("biz:supplier:add")
    @PostMapping
    public R<Void> save(@RequestBody Supplier supplier) {
        supplierMapper.insert(supplier);
        return R.ok();
    }

    @Operation(summary = "更新供应商")
    @SaCheckPermission("biz:supplier:edit")
    @PutMapping
    public R<Void> update(@RequestBody Supplier supplier) {
        supplierMapper.updateById(supplier);
        return R.ok();
    }

    @Operation(summary = "删除供应商")
    @SaCheckPermission("biz:supplier:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        supplierMapper.deleteById(id);
        return R.ok();
    }
}
