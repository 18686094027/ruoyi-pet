package org.dromara.biz.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员充值订单
 */
@Data
@TableName("member_recharge_order")
public class MemberRechargeOrder {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tenantId;

    /** 充值单号 RCxxxxxxxx */
    private String orderNo;

    private Long memberId;

    /** 充值门店 */
    private Long storeId;

    /** 充值金额（顾客实付） */
    private BigDecimal rechargeAmount;

    /** 赠送金额 */
    private BigDecimal giftAmount;

    /** 实际到账余额 = 充值 + 赠送 */
    private BigDecimal balanceAmount;

    /** 充值来源
     *  1-收银台现金 2-收银台微信 3-收银台支付宝 4-收银台银行卡
     *  5-小程序微信 6-小程序支付宝 7-后台手动 8-活动赠送
     */
    private Integer source;

    /** 支付方式 1-现金 2-微信 3-支付宝 4-银行卡 5-无(赠送) */
    private Integer payType;

    /** 支付状态 0-待支付 1-已支付 2-已取消 */
    private Integer payStatus;

    private LocalDateTime payTime;

    /** 第三方交易流水号 */
    private String transactionId;

    private Long operatorId;

    private String operatorName;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
