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
@TableName("boarding_track")
public class BoardingTrack extends BaseEntity {

    @JsonAlias("orderId")
    private Long boardingId;

    private Integer trackType;

    private LocalDateTime trackTime;

    private Long operatorId;

    private String operatorName;

    private String remark;

    @TableField(exist = false)
    private String orderNo;

    @TableField(exist = false)
    private String trackTypeName;
}
