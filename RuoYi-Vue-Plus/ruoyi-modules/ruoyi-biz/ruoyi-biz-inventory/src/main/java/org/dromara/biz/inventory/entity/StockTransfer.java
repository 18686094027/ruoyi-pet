package org.dromara.biz.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("stock_transfer")
public class StockTransfer extends BaseEntity {

    private String transferNo;

    private Long fromWarehouseId;

    private String fromWarehouseName;

    private Long toWarehouseId;

    private String toWarehouseName;

    private Long fromStoreId;

    private Long toStoreId;

    private Integer totalItems;

    private BigDecimal totalAmount;

    private Integer status;

    private LocalDateTime transferTime;

    private LocalDateTime receiveTime;

    private Long operatorId;

    private String operatorName;

    private String remark;
}
