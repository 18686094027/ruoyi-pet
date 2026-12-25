package org.dromara.biz.live.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.live.entity.LivePet;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface LivePetMapper extends BaseMapper<LivePet> {
}
