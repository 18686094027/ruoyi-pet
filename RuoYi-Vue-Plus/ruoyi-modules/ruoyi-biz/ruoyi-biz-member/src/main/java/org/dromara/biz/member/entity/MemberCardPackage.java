package org.dromara.biz.member.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("member_card_package")
public class MemberCardPackage extends BaseEntity {

    private Long storeId;

    private String cardName;

    private Integer cardType;

    private Long serviceItemId;

    private String serviceItemName;

    private Integer totalTimes;

    private BigDecimal salePrice;

    private BigDecimal originalPrice;

    private Integer validDays;

    private String description;

    private String mainImage;

    private Integer status;
}
