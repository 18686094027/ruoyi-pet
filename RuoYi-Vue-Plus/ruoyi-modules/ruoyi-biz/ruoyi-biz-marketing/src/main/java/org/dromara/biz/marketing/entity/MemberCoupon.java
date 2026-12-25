package org.dromara.biz.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("member_coupon")
public class MemberCoupon extends BaseEntity {

    private Long storeId;

    private Long memberId;

    private Long couponId;

    private String couponName;

    private Integer couponType;

    private BigDecimal amount;

    private BigDecimal minAmount;

    private LocalDateTime receiveTime;

    private LocalDateTime expireTime;

    private LocalDateTime useTime;

    private Long useOrderId;

    private Integer status;
}
