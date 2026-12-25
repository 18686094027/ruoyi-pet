package org.dromara.biz.member.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("member")
public class Member {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tenantId;

    private Long storeId;

    private String memberNo;

    private String phone;

    private String password;

    private String nickname;

    private String avatar;

    private String openid;

    private String unionid;

    private String realName;

    private Integer gender;

    private LocalDateTime birthday;

    private Long levelId;

    private Integer points;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private BigDecimal balance;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private BigDecimal totalSpent;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private BigDecimal totalRecharge;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private BigDecimal totalGift;

    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer orderCount;

    private LocalDateTime lastOrderTime;

    private String source;

    private Integer status;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private Integer deleted;

    @Version
    private Integer version;

    @TableField(exist = false)
    private String levelName;

    @TableField(exist = false)
    private BigDecimal discountRate;
}
