package org.dromara.biz.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;

/**
 * 订单Mapper
 */
@Mapper
public interface OrderMapper extends BaseMapper<Order> {
}
