package org.dromara.biz.order.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.order.entity.Order;
import org.dromara.biz.order.mapper.OrderMapper;
import org.dromara.biz.order.service.OrderService;
import org.springframework.stereotype.Service;

@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {
}
