package org.dromara.biz.cashier.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("cashier_order_item")
public class CashierOrderItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long cashierId;
    private Integer itemType;
    private Long productId;
    private Long skuId;
    private Long serviceId;
    private String itemName;
    private String itemImage;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal totalAmount;
    private Long employeeId;
    private LocalDateTime createdAt;

    @TableLogic
    private Integer deleted;
}
