package org.dromara.biz.commission.service;

import org.dromara.biz.commission.entity.CommissionRecord;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface CommissionService {

    BigDecimal calculateCommission(Long userId, BigDecimal amount, Integer itemType, Long itemId);

    void generateCommissionFromOrder(Long userId, BigDecimal orderAmount, Integer orderType, Long orderId, String orderNo);

    List<CommissionRecord> settlementByUser(Long userId, String startDate, String endDate);

    int calculateByTimeRange(LocalDateTime startTime, LocalDateTime endTime);
}
