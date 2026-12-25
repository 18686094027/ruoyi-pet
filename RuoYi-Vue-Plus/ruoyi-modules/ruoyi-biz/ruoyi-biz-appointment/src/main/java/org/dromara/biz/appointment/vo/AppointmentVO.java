package org.dromara.biz.appointment.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AppointmentVO {

    private Long id;
    private String appointmentNo;
    private Long memberId;
    private String memberName;
    private String memberPhone;
    private Long petId;
    private String petName;
    private String petBreed;
    private Integer serviceType;
    private Long serviceItemId;
    private String serviceItemName;
    private String serviceName;
    private LocalDate appointmentDate;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer duration;
    private Long employeeId;
    private String employeeName;
    private BigDecimal totalAmount;
    private BigDecimal price;
    private BigDecimal paidAmount;
    private Integer payStatus;
    private Integer status;
    private String source;
    private String remark;
    private String cancelReason;
    private Long serviceOrderId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
