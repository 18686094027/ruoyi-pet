package org.dromara.biz.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("points_rule")
public class PointsRule extends BaseEntity {

    private Long storeId;

    private String ruleName;

    private Integer ruleType;

    private Integer pointsValue;

    private String description;

    private Integer status;
}
