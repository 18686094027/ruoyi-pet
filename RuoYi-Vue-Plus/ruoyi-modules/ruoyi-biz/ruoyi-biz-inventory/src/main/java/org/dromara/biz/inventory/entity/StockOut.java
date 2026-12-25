package org.dromara.biz.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stock_out")
public class StockOut extends BaseEntity {

    private String orderNo;
    private Long warehouseId;
    private Long productId;
    private String productName;
    private Long skuId;
    private String skuName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private Integer outType;
    private String relationType;
    private Long relationId;
    private BigDecimal totalAmount;
    private Long operatorId;
    private String operatorName;
    private Integer status;
    private String remark;
}
