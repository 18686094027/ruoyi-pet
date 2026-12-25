package org.dromara.biz.product.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.product.entity.Product;
import org.apache.ibatis.annotations.Mapper;

/**
 * 商品Mapper
 */
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
}
