package org.dromara.biz.service.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("pet_service_order")
public class PetServiceOrder extends BaseEntity {

    private String orderNo;

    private Long storeId;

    private Long appointmentId;

    private Long memberId;
    private String memberName;

    private Long petId;
    private String petName;
    private String petBreed;

    private Long serviceItemId;
    private String serviceItemName;

    private Long staffId;
    private String staffName;

    private LocalDateTime appointmentTime;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    private BigDecimal price;

    private Integer status;
    private Integer payStatus;

    private String remark;

    private LocalDateTime completeTime;
}
