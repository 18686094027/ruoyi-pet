package org.dromara.biz.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("promotion_activity")
public class PromotionActivity extends BaseEntity {

    private Long storeId;

    private String activityName;

    private Integer activityType;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private BigDecimal minAmount;

    private BigDecimal discountAmount;

    private Integer status;

    private String description;

    private String applicableIds;
}
