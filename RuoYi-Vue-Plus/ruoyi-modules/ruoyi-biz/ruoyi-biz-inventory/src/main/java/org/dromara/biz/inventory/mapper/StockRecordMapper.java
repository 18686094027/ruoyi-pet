package org.dromara.biz.inventory.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.inventory.entity.StockRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface StockRecordMapper extends BaseMapper<StockRecord> {
}
