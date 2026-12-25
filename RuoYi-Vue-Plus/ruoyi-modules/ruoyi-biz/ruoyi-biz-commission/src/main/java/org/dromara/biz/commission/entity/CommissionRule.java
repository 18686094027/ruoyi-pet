package org.dromara.biz.commission.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("commission_rule")
public class CommissionRule extends BaseEntity {

    private Long storeId;

    private String ruleName;

    private Integer ruleType;

    private Integer itemType;

    private Long itemId;

    private String itemName;

    private BigDecimal rate;

    private BigDecimal fixedAmount;

    private Integer scopeType;

    private Long userId;

    private String remark;

    private Integer status;
}
