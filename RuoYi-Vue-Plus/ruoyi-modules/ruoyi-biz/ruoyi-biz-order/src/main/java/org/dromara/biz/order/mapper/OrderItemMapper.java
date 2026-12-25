package org.dromara.biz.order.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.order.entity.OrderItem;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderItemMapper extends BaseMapper<OrderItem> {
}
