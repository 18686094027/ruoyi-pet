package org.dromara.biz.member.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("member_store_account")
public class MemberStoreAccount {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long memberId;

    private Long storeId;

    private Long tenantId;

    private BigDecimal balance;

    private BigDecimal totalRecharge;

    private BigDecimal totalGift;

    private BigDecimal totalSpent;

    private Integer orderCount;

    private Integer points;

    private LocalDateTime lastOrderTime;

    @Version
    private Integer version;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableField(exist = false)
    private String storeName;
}
