package org.dromara.biz.inventory.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.service.InventoryService;
import org.springframework.stereotype.Service;

@Service
public class InventoryServiceImpl extends ServiceImpl<InventoryMapper, Inventory> implements InventoryService {
}
