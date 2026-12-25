package org.dromara.biz.health.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.biz.common.base.BaseEntity;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pet_vaccine_record")
public class PetVaccineRecord extends BaseEntity {

    private Long petId;

    private Long storeId;

    private String vaccineName;

    private String vaccineType;

    private LocalDate vaccineDate;

    private LocalDate expireDate;

    private String batchNo;

    private Long operatorId;

    private String operatorName;

    private String reaction;

    private String remark;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String petBreed;
}
