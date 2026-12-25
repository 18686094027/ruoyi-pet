package org.dromara.biz.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("inventory")
public class Inventory extends BaseEntity {

    private Long warehouseId;

    private Long productId;

    private Long skuId;

    private Integer quantity;

    private Integer lockedQty;

    private Integer warningQty;

    private BigDecimal costPrice;

    private String batchNo;

    private LocalDate productionDate;

    private LocalDate expireDate;
}
