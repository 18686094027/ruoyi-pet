package org.dromara.biz.product.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.biz.common.result.R;
import org.dromara.biz.product.entity.ProductCategory;
import org.dromara.biz.product.service.ProductCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "商品分类")
@RestController
@RequestMapping("/product-category")
@RequiredArgsConstructor
public class ProductCategoryController {

    private final ProductCategoryService categoryService;

    @Operation(summary = "全部分类列表")
    @SaCheckPermission("biz:product-category:query")
    @GetMapping("/list")
    public R<List<ProductCategory>> list() {
        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductCategory::getStatus, 1).orderByAsc(ProductCategory::getSort);
        return R.ok(categoryService.list(wrapper));
    }

    @Operation(summary = "顶级分类列表")
    @SaCheckPermission("biz:product-category:query")
    @GetMapping("/top")
    public R<List<ProductCategory>> top() {
        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(ProductCategory::getParentId, 0L).or().isNull(ProductCategory::getParentId))
                .eq(ProductCategory::getStatus, 1).orderByAsc(ProductCategory::getSort);
        return R.ok(categoryService.list(wrapper));
    }

    @Operation(summary = "子分类列表")
    @SaCheckPermission("biz:product-category:query")
    @GetMapping("/children/{parentId}")
    public R<List<ProductCategory>> children(@PathVariable Long parentId) {
        LambdaQueryWrapper<ProductCategory> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProductCategory::getParentId, parentId).eq(ProductCategory::getStatus, 1).orderByAsc(ProductCategory::getSort);
        return R.ok(categoryService.list(wrapper));
    }

    @Operation(summary = "分类详情")
    @SaCheckPermission("biz:product-category:query")
    @GetMapping("/{id}")
    public R<ProductCategory> getById(@PathVariable Long id) {
        return R.ok(categoryService.getById(id));
    }
}
