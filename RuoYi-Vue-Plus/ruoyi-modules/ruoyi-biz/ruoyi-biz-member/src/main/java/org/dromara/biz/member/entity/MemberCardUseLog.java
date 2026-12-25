package org.dromara.biz.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("member_card_use_log")
public class MemberCardUseLog extends BaseEntity {

    private Long storeId;

    private Long memberId;

    private Long cardId;

    private Long orderId;

    private String orderNo;

    private Long staffId;

    private String staffName;

    private Integer usedTimes;

    private LocalDateTime useTime;

    private String remark;
}
