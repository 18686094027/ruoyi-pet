package org.dromara.biz.boarding.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonAlias;
import org.dromara.biz.common.base.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("boarding_record")
public class BoardingRecord extends BaseEntity {

    @JsonAlias("orderId")
    private Long boardingId;

    private LocalDateTime recordTime;

    private Integer recordType;

    private String content;

    private Long operatorId;

    private String operatorName;

    private String images;

    @TableField(exist = false)
    private String orderNo;

    @TableField(exist = false)
    private String petName;

    @TableField(exist = false)
    private String feederName;
}
