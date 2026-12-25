package org.dromara.biz.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.biz.common.base.BaseEntity;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pet_deworm_record")
public class PetDewormRecord extends BaseEntity {

    private Long petId;

    private Long storeId;

    private Integer dewormType;

    private String medicineName;

    private String dosage;

    private LocalDate dewormDate;

    private LocalDate nextDewormDate;

    private Long operatorId;

    private String operatorName;

    private String remark;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String petBreed;
}
