package org.dromara.biz.service.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("staff_schedule")
public class StaffSchedule extends BaseEntity {

    private Long storeId;

    private Long userId;

    private String userName;

    private String scheduleDate;

    private Integer shiftType;

    private String startTime;

    private String endTime;

    private Integer status;

    private String remark;
}
