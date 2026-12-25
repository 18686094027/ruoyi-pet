package org.dromara.biz.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 会员余额变动流水
 */
@Data
@TableName("member_balance_log")
public class MemberBalanceLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tenantId;

    private Long memberId;

    /** 变动金额（正数=增加 负数=扣减） */
    private BigDecimal amount;

    /** 变动后余额 */
    private BigDecimal balance;

    /** 变动类型 1-充值 2-消费 3-退款 4-赠送 5-调账 */
    private Integer type;

    /** 充值来源/变动来源
     *  1-收银台现金 2-收银台微信 3-收银台支付宝 4-收银台银行卡
     *  5-小程序微信 6-小程序支付宝 7-后台手动 8-活动赠送 9-消费扣款
     */
    private Integer source;

    /** 支付方式 1-现金 2-微信 3-支付宝 4-银行卡 5-无(赠送/退款) */
    private Integer payType;

    /** 赠送金额（充值时可能带赠送） */
    private BigDecimal giftAmount;

    /** 关联单号（充值单号/消费订单号） */
    private String orderNo;

    /** 门店ID */
    private Long storeId;

    /** 操作人ID */
    private Long operatorId;

    /** 操作人姓名 */
    private String operatorName;

    private String remark;

    private LocalDateTime createdAt;

    private Integer deleted;

    @TableField(exist = false)
    private String typeName;

    @TableField(exist = false)
    private String sourceName;
}
