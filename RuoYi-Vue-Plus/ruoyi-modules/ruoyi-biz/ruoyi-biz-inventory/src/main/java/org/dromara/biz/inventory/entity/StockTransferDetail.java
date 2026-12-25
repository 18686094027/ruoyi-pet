package org.dromara.biz.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stock_transfer_detail")
public class StockTransferDetail extends BaseEntity {

    private Long transferId;

    private Long productId;

    private String productName;

    private Long skuId;

    private Integer quantity;

    private BigDecimal costPrice;

    private BigDecimal amount;

    private LocalDateTime receiveTime;
}
