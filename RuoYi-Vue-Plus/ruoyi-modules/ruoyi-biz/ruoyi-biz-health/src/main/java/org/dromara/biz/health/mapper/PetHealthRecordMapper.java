package org.dromara.biz.health.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.health.entity.PetHealthRecord;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PetHealthRecordMapper extends BaseMapper<PetHealthRecord> {
}
