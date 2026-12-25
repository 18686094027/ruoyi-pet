package org.dromara.biz.cashier.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("cashier_order")
public class CashierOrder extends BaseEntity {

    private String orderNo;
    private Long memberId;
    private Long storeId;
    private Integer orderType;
    private BigDecimal totalAmount;
    private BigDecimal payAmount;
    private BigDecimal discountAmount;
    private BigDecimal changeAmount;
    private Integer payType;
    private String payMchId;
    private String payDetail;
    private Integer status;
    private Long cashierId;
    private String cashierName;
    private String remark;
}
