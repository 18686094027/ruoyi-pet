package org.dromara.biz.commission.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("commission_record")
public class CommissionRecord extends BaseEntity {

    private Long storeId;

    private Long userId;

    private String userName;

    private Long sourceOrderId;

    private String sourceOrderNo;

    private Integer sourceOrderType;

    private Long ruleId;

    private String ruleName;

    private BigDecimal sourceAmount;

    private BigDecimal commissionAmount;

    private LocalDate settleDate;

    private Integer settleStatus;

    private String remark;
}
