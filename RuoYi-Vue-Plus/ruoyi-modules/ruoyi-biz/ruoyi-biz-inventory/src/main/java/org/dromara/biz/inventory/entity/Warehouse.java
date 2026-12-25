package org.dromara.biz.inventory.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("warehouse")
public class Warehouse extends BaseEntity {

    private String warehouseName;

    private String warehouseCode;

    private Integer warehouseType;

    private String address;

    private String manager;

    private String phone;

    private String contact;

    private String contactPhone;

    private Long storeId;

    private BigDecimal area;

    private Integer isDefault;

    private Integer status;
}
