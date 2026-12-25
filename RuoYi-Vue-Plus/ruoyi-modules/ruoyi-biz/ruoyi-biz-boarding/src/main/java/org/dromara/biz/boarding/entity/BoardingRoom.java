package org.dromara.biz.boarding.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonAlias;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("boarding_room")
public class BoardingRoom extends BaseEntity {

    @JsonAlias({"shopId"})
    private Long storeId;

    private String roomNo;

    private String roomName;

    private Integer roomType;

    private BigDecimal area;

    @JsonAlias({"price", "dayPrice", "priceDay", "dayPriceAmount", "pricePerDay"})
    private BigDecimal dailyPrice;

    @JsonAlias({"hourPrice", "priceHour", "hourPriceAmount", "pricePerHour"})
    private BigDecimal hourlyPrice;

    private Integer capacity;

    @JsonAlias({"petTypeId", "petTypeIds"})
    private Integer petType;

    @JsonAlias({"desc", "roomDesc", "roomDescribe", "facilityDesc"})
    private String description;

    private String remark;

    @JsonAlias({"roomStatus", "state"})
    private Integer status;

    @TableField(exist = false)
    private String storeName;

    @TableField(exist = false)
    private String roomTypeName;

    @TableField(exist = false)
    private String petTypeName;

    @TableField(exist = false)
    private String statusName;
}
