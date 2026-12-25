package org.dromara.biz.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("member_card")
public class MemberCard extends BaseEntity {

    private Long storeId;

    private Long memberId;

    private Long cardPackageId;

    private String cardName;

    private Integer cardType;

    private Integer totalTimes;

    private Integer usedTimes;

    private Integer remainTimes;

    private BigDecimal purchasePrice;

    private LocalDate expireDate;

    private LocalDateTime purchaseTime;

    private Integer status;

    private String remark;
}
