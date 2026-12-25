package org.dromara.biz.inventory.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.inventory.entity.StockRecord;
import org.dromara.biz.inventory.mapper.StockRecordMapper;
import org.dromara.biz.inventory.service.StockRecordService;
import org.springframework.stereotype.Service;

@Service
public class StockRecordServiceImpl extends ServiceImpl<StockRecordMapper, StockRecord> implements StockRecordService {
}
