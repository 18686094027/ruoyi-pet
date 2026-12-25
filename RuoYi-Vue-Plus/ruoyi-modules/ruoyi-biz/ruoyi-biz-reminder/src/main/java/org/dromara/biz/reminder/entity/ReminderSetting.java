package org.dromara.biz.reminder.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("reminder_setting")
public class ReminderSetting extends BaseEntity {

    private Long storeId;

    private Integer reminderType;

    private String typeName;

    private Integer enabled;

    private Integer advanceDays;

    private Integer advanceHours;

    private String channels;

    private String template;

    private String remark;
}
