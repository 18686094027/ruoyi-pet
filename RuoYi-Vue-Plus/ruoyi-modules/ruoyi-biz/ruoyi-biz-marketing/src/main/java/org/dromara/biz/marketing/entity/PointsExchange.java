package org.dromara.biz.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("points_exchange")
public class PointsExchange extends BaseEntity {

    private Long storeId;

    private String exchangeName;

    private Integer exchangeType;

    private Long productId;

    private Integer pointsRequired;

    private BigDecimal costPrice;

    private Integer stock;

    private Integer exchangedCount;

    private String image;

    private String description;

    private Integer status;
}
