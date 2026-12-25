package org.dromara.biz.commission.service.impl;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.dromara.biz.commission.entity.CommissionRecord;

import org.dromara.biz.commission.entity.CommissionRule;

import org.dromara.biz.commission.mapper.CommissionRecordMapper;

import org.dromara.biz.commission.mapper.CommissionRuleMapper;

import org.dromara.biz.commission.service.CommissionService;

import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;



import java.math.BigDecimal;

import java.math.RoundingMode;

import java.time.LocalDate;

import java.time.LocalDateTime;

import java.util.List;



@Slf4j
@Service

@RequiredArgsConstructor

public class CommissionServiceImpl implements CommissionService {



    private final CommissionRuleMapper ruleMapper;

    private final CommissionRecordMapper recordMapper;

    private final SysUserMapper userMapper;



    @Override

    public BigDecimal calculateCommission(Long userId, BigDecimal amount, Integer itemType, Long itemId) {

        LambdaQueryWrapper<CommissionRule> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(CommissionRule::getStatus, 1);

        wrapper.eq(CommissionRule::getItemType, itemType);

        wrapper.and(w -> w.eq(CommissionRule::getUserId, userId).or().eq(CommissionRule::getScopeType, 1));

        if (itemId != null) wrapper.and(w -> w.eq(CommissionRule::getItemId, itemId).or().isNull(CommissionRule::getItemId));

        wrapper.last("limit 1");



        CommissionRule rule = ruleMapper.selectOne(wrapper);

        if (rule == null || amount == null) return BigDecimal.ZERO;



        if (rule.getRate() != null && rule.getRate().compareTo(BigDecimal.ZERO) > 0) {
            if (rule.getRate().compareTo(BigDecimal.ONE) > 0) {
                log.warn("提成比例异常: userId={}, rate={}, 超过100%, 已忽略", userId, rule.getRate());
                return BigDecimal.ZERO;
            }
            return amount.multiply(rule.getRate()).setScale(2, RoundingMode.HALF_UP);
        }

        if (rule.getFixedAmount() != null) return rule.getFixedAmount();

        return BigDecimal.ZERO;

    }



    @Override

    public void generateCommissionFromOrder(Long userId, BigDecimal orderAmount, Integer orderType, Long orderId, String orderNo) {

        BigDecimal commission = calculateCommission(userId, orderAmount, orderType, null);

        if (commission == null || commission.compareTo(BigDecimal.ZERO) <= 0) return;

        LambdaQueryWrapper<CommissionRecord> existWrapper = new LambdaQueryWrapper<>();
        existWrapper.eq(CommissionRecord::getSourceOrderId, orderId)
                .eq(CommissionRecord::getUserId, userId)
                .last("limit 1");
        if (recordMapper.selectOne(existWrapper) != null) return;



        CommissionRecord record = new CommissionRecord();

        record.setUserId(userId);

        SysUser user = userMapper.selectById(userId);

        if (user != null) record.setUserName(user.getNickName() != null ? user.getNickName() : user.getUserName());

        record.setSourceOrderId(orderId);

        record.setSourceOrderNo(orderNo);

        record.setSourceOrderType(orderType);

        record.setSourceAmount(orderAmount);

        record.setCommissionAmount(commission);

        record.setSettleStatus(0);

        recordMapper.insert(record);

    }



    @Override

    public List<CommissionRecord> settlementByUser(Long userId, String startDate, String endDate) {

        LambdaQueryWrapper<CommissionRecord> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(CommissionRecord::getUserId, userId);

        wrapper.eq(CommissionRecord::getSettleStatus, 0);

        if (startDate != null) wrapper.ge(CommissionRecord::getCreatedAt, startDate);

        if (endDate != null) wrapper.le(CommissionRecord::getCreatedAt, endDate);

        wrapper.orderByDesc(CommissionRecord::getCreatedAt);

        return recordMapper.selectList(wrapper);

    }



    @Override

    public int calculateByTimeRange(LocalDateTime startTime, LocalDateTime endTime) {

        LambdaQueryWrapper<CommissionRecord> wrapper = new LambdaQueryWrapper<>();

        if (startTime != null) wrapper.ge(CommissionRecord::getCreatedAt, startTime);

        if (endTime != null) wrapper.le(CommissionRecord::getCreatedAt, endTime);

        return Math.toIntExact(recordMapper.selectCount(wrapper));

    }

}
