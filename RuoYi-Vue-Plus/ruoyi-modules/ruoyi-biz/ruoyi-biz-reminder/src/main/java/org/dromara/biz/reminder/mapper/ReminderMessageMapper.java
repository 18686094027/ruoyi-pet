package org.dromara.biz.reminder.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.dromara.biz.reminder.entity.ReminderMessage;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ReminderMessageMapper extends BaseMapper<ReminderMessage> {
}
