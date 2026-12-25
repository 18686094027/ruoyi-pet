package org.dromara.biz.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("order_refund")
public class OrderRefund extends BaseEntity {

    private String refundNo;

    private Long storeId;

    private Long orderId;

    private String orderNo;

    private Long memberId;

    private BigDecimal refundAmount;

    private BigDecimal totalAmount;

    private Integer refundType;

    private Integer refundReason;

    private String refundRemark;

    private Integer refundStatus;

    private LocalDateTime refundTime;

    private Long operatorId;

    private String operatorName;
}
