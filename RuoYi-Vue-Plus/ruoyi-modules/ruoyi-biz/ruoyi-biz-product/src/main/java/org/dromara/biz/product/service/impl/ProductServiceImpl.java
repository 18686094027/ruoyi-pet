package org.dromara.biz.product.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.product.entity.Product;
import org.dromara.biz.product.mapper.ProductMapper;
import org.dromara.biz.product.service.ProductService;
import org.springframework.stereotype.Service;

@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {
}
