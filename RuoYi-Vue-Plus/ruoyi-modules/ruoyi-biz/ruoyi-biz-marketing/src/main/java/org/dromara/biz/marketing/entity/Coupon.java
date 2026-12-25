package org.dromara.biz.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("coupon")
public class Coupon extends BaseEntity {

    private Long storeId;

    private String couponName;

    private String couponCode;

    private Integer couponType;

    private BigDecimal amount;

    private BigDecimal minAmount;

    private BigDecimal discountRate;

    private Integer totalCount;

    private Integer usedCount;

    private Integer receivedCount;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Integer perLimit;

    private Integer applicableType;

    private String applicableIds;

    private String description;

    private Integer status;
}
