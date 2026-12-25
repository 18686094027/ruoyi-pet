package org.dromara.biz.product.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.entity.SysStore;
import org.dromara.biz.common.mapper.SysStoreMapper;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.product.entity.Product;
import org.dromara.biz.product.entity.ProductCategory;
import org.dromara.biz.product.mapper.ProductCategoryMapper;
import org.dromara.biz.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import cn.dev33.satoken.annotation.SaCheckPermission;

import java.util.*;
import java.util.stream.Collectors;

@Tag(name = "商品管理")
@RestController
@RequestMapping("/product")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final DeptStoreScope deptStoreScope;
    private final ProductCategoryMapper categoryMapper;
    private final SysStoreMapper storeMapper;

    private static final Map<Integer, String> PRODUCT_TYPE_NAMES = Map.of(1, "实物商品", 2, "服务商品", 3, "虚拟商品", 4, "套餐");
    private static final Map<Integer, String> STATUS_NAMES = Map.of(0, "下架", 1, "上架", 2, "预售");

    @Operation(summary = "分页查询商品")
    @SaCheckPermission("biz:product:query")
    @GetMapping("/page")
    public R<PageResult<Product>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Integer productType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long storeId) {

        Page<Product> page = pageQuery.build();
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Product::getProductName, keyword)
                    .or().like(Product::getProductCode, keyword)
                    .or().like(Product::getBarcode, keyword));
        }
        if (categoryId != null) wrapper.eq(Product::getCategoryId, categoryId);
        if (productType != null) wrapper.eq(Product::getProductType, productType);
        if (status != null) wrapper.eq(Product::getStatus, status);
        if (storeId != null) wrapper.eq(Product::getStoreId, storeId);
        deptStoreScope.applyScope(wrapper, Product::getStoreId);
        wrapper.orderByDesc(Product::getCreatedAt);

        Page<Product> result = productService.page(page, wrapper);
        fillDisplayNames(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "商品列表(不分页)")
    @SaCheckPermission("biz:product:query")
    @GetMapping("/list")
    public R<?> list(@RequestParam(required = false) Integer status,
                     @RequestParam(required = false) Integer productType,
                     @RequestParam(required = false) Long storeId) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(Product::getStatus, status);
        if (productType != null) wrapper.eq(Product::getProductType, productType);
        if (storeId != null) wrapper.eq(Product::getStoreId, storeId);
        deptStoreScope.applyScope(wrapper, Product::getStoreId);
        wrapper.orderByAsc(Product::getSort).orderByDesc(Product::getCreatedAt);
        List<Product> list = productService.list(wrapper);
        fillDisplayNames(list);
        return R.ok(list);
    }

    @Operation(summary = "商品详情")
    @SaCheckPermission("biz:product:query")
    @GetMapping("/{id}")
    public R<Product> getById(@PathVariable Long id) {
        Product product = productService.getById(id);
        if (product == null) {
            return R.fail("商品不存在");
        }
        deptStoreScope.requireCovered(product.getStoreId(), "该商品");
        fillDisplayNames(Collections.singletonList(product));
        return R.ok(product);
    }

    @Operation(summary = "新增商品")
    @SaCheckPermission("biz:product:add")
    @PostMapping
    public R<Void> save(@RequestBody Product product) {
        product.setStoreId(deptStoreScope.resolveStoreId(product.getStoreId()));
        productService.save(product);
        return R.ok();
    }

    @Operation(summary = "更新商品")
    @SaCheckPermission("biz:product:edit")
    @PutMapping
    public R<Void> update(@RequestBody Product product) {
        Product exists = productService.getById(product.getId());
        if (exists == null) {
            return R.fail("商品不存在");
        }
        deptStoreScope.requireOwned(exists.getStoreId(), "该商品");
        if (product.getStoreId() != null) {
            deptStoreScope.requireOwned(product.getStoreId(), "目标店铺");
        }
        productService.updateById(product);
        return R.ok();
    }

    @Operation(summary = "按条码查商品(扫码枪)")
    @SaCheckPermission("biz:product:query")
    @GetMapping("/by-barcode")
    public R<Product> byBarcode(@RequestParam String barcode) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        wrapper.and(w -> w.eq(Product::getBarcode, barcode).or().eq(Product::getProductCode, barcode));
        deptStoreScope.applyScope(wrapper, Product::getStoreId);
        wrapper.last("LIMIT 1");
        return R.ok(productService.getOne(wrapper, false));
    }

    @Operation(summary = "删除商品")
    @SaCheckPermission("biz:product:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        Product exists = productService.getById(id);
        if (exists == null) {
            return R.fail("商品不存在");
        }
        deptStoreScope.requireOwned(exists.getStoreId(), "该商品");
        productService.removeById(id);
        return R.ok();
    }

    private void fillDisplayNames(List<Product> products) {
        if (products == null || products.isEmpty()) return;
        Set<Long> storeIds = products.stream()
                .map(Product::getStoreId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> categoryIds = products.stream()
                .map(Product::getCategoryId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> storeNames = new HashMap<>();
        if (!storeIds.isEmpty()) {
            List<SysStore> stores = storeMapper.selectList(new LambdaQueryWrapper<SysStore>().in(SysStore::getId, storeIds));
            for (SysStore store : stores) {
                storeNames.put(store.getId(), store.getStoreName());
            }
        }
        Map<Long, String> categoryNames = new HashMap<>();
        if (!categoryIds.isEmpty()) {
            List<ProductCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<ProductCategory>().in(ProductCategory::getId, categoryIds));
            for (ProductCategory category : categories) {
                categoryNames.put(category.getId(), category.getCategoryName());
            }
        }
        for (Product product : products) {
            product.setStoreName(storeNames.get(product.getStoreId()));
            product.setCategoryName(categoryNames.get(product.getCategoryId()));
            product.setProductTypeName(dictName(PRODUCT_TYPE_NAMES, product.getProductType()));
            product.setStatusName(dictName(STATUS_NAMES, product.getStatus()));
        }
    }

    private static String dictName(Map<Integer, String> dict, Integer code) {
        return code == null ? null : dict.get(code);
    }
}
