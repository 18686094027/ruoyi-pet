package org.dromara.biz.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stock_check_detail")
public class StockCheckDetail extends BaseEntity {

    private Long checkId;

    private Long productId;

    private String productName;

    private Long skuId;

    private Integer systemQty;

    private Integer actualQty;

    private Integer diffQty;

    private BigDecimal costPrice;

    private BigDecimal diffAmount;

    private String remark;
}
