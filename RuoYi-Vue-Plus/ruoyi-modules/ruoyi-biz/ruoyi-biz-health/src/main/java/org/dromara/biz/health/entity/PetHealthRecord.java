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
@TableName("pet_health_record")
public class PetHealthRecord extends BaseEntity {

    private Long petId;

    private Long storeId;

    private String recordTitle;

    private Integer recordType;

    private String diagnosis;

    private String symptom;

    private String treatment;

    private LocalDate visitDate;

    private String hospitalName;

    private Long operatorId;

    private String operatorName;

    private String attachments;

    private BigDecimal cost;

    private Integer recovered;

    private String remark;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String petBreed;
}
