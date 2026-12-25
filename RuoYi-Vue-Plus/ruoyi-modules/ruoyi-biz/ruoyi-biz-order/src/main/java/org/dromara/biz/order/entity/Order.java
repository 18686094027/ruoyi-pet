package org.dromara.biz.order.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("`order`")
public class Order extends BaseEntity {

    /** 订单编号 */
    private String orderNo;

    /** 会员ID */
    private Long memberId;

    /** 订单类型 */
    private Integer orderType;

    /** 订单总额 */
    private BigDecimal totalAmount;

    /** 实付金额 */
    private BigDecimal payAmount;

    /** 运费 */
    private BigDecimal freightAmount;

    /** 优惠金额 */
    private BigDecimal discountAmount;

    /** 优惠券金额 */
    private BigDecimal couponAmount;

    /** 积分抵扣 */
    private BigDecimal pointsAmount;

    /** 会员卡抵扣金额 */
    private BigDecimal balanceAmount;

    /** 实际收款金额(现金实收) */
    private BigDecimal receivedAmount;

    /** 找零金额 */
    private BigDecimal changeAmount;

    /** 订单状态 */
    private Integer orderStatus;

    /** 支付状态 */
    private Integer payStatus;

    /** 支付方式 */
    private Integer payType;

    /** 支付时间 */
    private LocalDateTime payTime;

    /** 交易流水号 */
    private String transactionId;

    /** 收货人 */
    private String receiverName;

    /** 收货人电话 */
    private String receiverPhone;

    /** 省 */
    private String receiverProvince;

    /** 市 */
    private String receiverCity;

    /** 区 */
    private String receiverDistrict;

    /** 详细地址 */
    private String receiverAddress;

    /** 快递公司 */
    private String expressCompany;

    /** 快递单号 */
    private String expressNo;

    /** 发货时间 */
    private LocalDateTime deliverTime;

    /** 收货时间 */
    private LocalDateTime receiveTime;

    /** 用户备注 */
    private String userRemark;

    /** 管理员备注 */
    private String adminRemark;

    /** 来源 */
    private String source;

    /** 所属门店ID */
    private Long storeId;
}

