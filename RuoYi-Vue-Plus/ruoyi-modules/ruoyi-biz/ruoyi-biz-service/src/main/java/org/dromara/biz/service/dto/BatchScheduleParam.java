package org.dromara.biz.service.dto;

import lombok.Data;

import java.util.List;

@Data
public class BatchScheduleParam {
    private List<Long> staffIds;
    private java.util.Map<Long, String> userNames;
    private String startDate;
    private String endDate;
    private Integer shiftType;
    private Integer startTime;
    private Integer endTime;
    private Integer status;
    private String remark;
}
