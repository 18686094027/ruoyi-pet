package org.dromara.biz.product.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.common.base.BaseService;
import org.dromara.biz.product.entity.ProductCategory;
import org.dromara.biz.product.mapper.ProductCategoryMapper;
import org.dromara.biz.product.service.ProductCategoryService;
import org.springframework.stereotype.Service;

@Service
public class ProductCategoryServiceImpl extends ServiceImpl<ProductCategoryMapper, ProductCategory> implements ProductCategoryService, BaseService<ProductCategory> {
}
