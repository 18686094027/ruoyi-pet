package org.dromara.biz.reminder.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("reminder_message")
public class ReminderMessage extends BaseEntity {

    private Long storeId;

    private Integer reminderType;

    private String title;

    private String content;

    private Long targetUserId;

    private Long targetMemberId;

    private Long relatedId;

    private String relatedNo;

    private LocalDateTime scheduledTime;

    private LocalDateTime sentTime;

    private Integer sendStatus;

    private Integer readStatus;

    private String channel;
}
