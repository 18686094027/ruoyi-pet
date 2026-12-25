package org.dromara.biz.common.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.common.entity.SysTenant;
import org.apache.ibatis.annotations.Mapper;

/**
 * 租户Mapper
 */
@Mapper
public interface SysTenantMapper extends BaseMapper<SysTenant> {
}
