package org.dromara.biz.marketing.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("points_exchange_record")
public class PointsExchangeRecord extends BaseEntity {

    private Long storeId;

    private Long memberId;

    private Long exchangeId;

    private String exchangeName;

    private Integer pointsUsed;

    private Integer exchangeType;

    private Long productId;

    private Integer quantity;

    private Integer status;

    private String remark;
}
