package org.dromara.biz.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.biz.common.base.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pet_weight_record")
public class PetWeightRecord extends BaseEntity {

    private Long petId;

    private Long storeId;

    private BigDecimal weight;

    private LocalDate recordDate;

    private String remark;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String petBreed;
}
