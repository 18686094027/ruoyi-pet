package org.dromara.biz.boarding.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import org.dromara.biz.boarding.entity.BoardingOrder;
import org.dromara.biz.boarding.entity.BoardingRoom;
import org.dromara.biz.boarding.entity.BoardingTrack;
import org.dromara.biz.boarding.mapper.BoardingOrderMapper;
import org.dromara.biz.boarding.mapper.BoardingRoomMapper;
import org.dromara.biz.boarding.mapper.BoardingTrackMapper;
import org.dromara.biz.boarding.service.BoardingService;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class BoardingServiceImpl extends ServiceImpl<BoardingOrderMapper, BoardingOrder> implements BoardingService {

    private final BoardingRoomMapper roomMapper;
    private final BoardingTrackMapper trackMapper;
    private final SysUserMapper userMapper;

    private static final BigDecimal MIN_AMOUNT = new BigDecimal("0.01");

    public static final int TRACK_REGISTER = 1;
    public static final int TRACK_CHECK_IN = 2;
    public static final int TRACK_CHECK_OUT = 3;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean save(BoardingOrder entity) {
        boolean saved = super.save(entity);
        if (saved) {
            LocalDateTime registerTime = entity.getCreatedAt() != null ? entity.getCreatedAt() : LocalDateTime.now();
            writeTrack(entity.getId(), TRACK_REGISTER, registerTime, "登记寄养单");
        }
        return saved;
    }

    private void writeTrack(Long boardingId, int trackType, LocalDateTime trackTime, String remark) {
        if (boardingId == null) return;
        BoardingTrack track = new BoardingTrack();
        track.setBoardingId(boardingId);
        track.setTrackType(trackType);
        track.setTrackTime(trackTime);
        track.setRemark(remark);
        Long userId = SecurityUtils.getUserId();
        String userName = null;
        if (userId != null) {
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                userName = user.getNickName() != null ? user.getNickName() : user.getUserName();
            }
        }
        track.setOperatorId(userId);
        track.setOperatorName(userName != null ? userName : "系统");
        trackMapper.insert(track);
    }

    @Override
    public BigDecimal calculateFee(LocalDateTime startTime, LocalDateTime endTime, BoardingRoom room, Integer boardType) {
        if (startTime == null || endTime == null) return BigDecimal.ZERO;
        if (endTime.isBefore(startTime)) return BigDecimal.ZERO;

        Duration duration = Duration.between(startTime, endTime);
        long totalSeconds = duration.toSeconds();
        if (totalSeconds <= 0) totalSeconds = 1;

        boolean hourly = boardType != null && boardType == 2;
        BigDecimal price = hourly ? room.getHourlyPrice() : room.getDailyPrice();
        if (price == null) return BigDecimal.ZERO;

        long units;
        if (hourly) {
            units = Math.max(1L, (long) Math.ceil(totalSeconds / 3600.0));
        } else {
            units = Math.max(1L, (long) Math.ceil(totalSeconds / 86400.0));
        }

        return price.multiply(BigDecimal.valueOf(units)).setScale(2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkIn(Long boardingId) {
        BoardingOrder order = this.getById(boardingId);
        if (order == null) throw new BusinessException("寄养单不存在");

        Integer currentStatus = order.getOrderStatus();
        if (currentStatus != null && currentStatus != 0) {
            throw new BusinessException("当前状态(" + currentStatus + ")不能办理入住");
        }

        LocalDateTime now = LocalDateTime.now();
        LambdaUpdateWrapper<BoardingOrder> uw = new LambdaUpdateWrapper<>();
        uw.eq(BoardingOrder::getId, boardingId)
          .eq(BoardingOrder::getOrderStatus, 0)
          .set(BoardingOrder::getOrderStatus, 1)
          .set(BoardingOrder::getStartTime, now);

        Long userId = SecurityUtils.getUserId();
        if (userId != null) {
            uw.set(BoardingOrder::getOperatorId, userId);
            SysUser user = userMapper.selectById(userId);
            if (user != null) {
                uw.set(BoardingOrder::getOperatorName,
                    user.getNickName() != null ? user.getNickName() : user.getUserName());
            }
        }

        int affected = this.baseMapper.update(null, uw);
        if (affected == 0) {
            throw new BusinessException("入住失败，寄养单状态已变更或被其他操作抢占");
        }
        writeTrack(boardingId, TRACK_CHECK_IN, now, "办理入住");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkOut(Long boardingId, BigDecimal actualAmount) {
        BoardingOrder order = this.getById(boardingId);
        if (order == null) throw new BusinessException("寄养单不存在");

        Integer currentStatus = order.getOrderStatus();
        if (currentStatus == null || currentStatus != 1) {
            throw new BusinessException("当前状态不能办理离店");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = order.getStartTime();

        BoardingRoom room = roomMapper.selectById(order.getRoomId());
        BigDecimal shouldPay = BigDecimal.ZERO;
        if (room != null && startTime != null) {
            shouldPay = calculateFee(startTime, now, room, order.getBoardType());
        } else if (order.getTotalAmount() != null) {
            shouldPay = order.getTotalAmount();
        }

        BigDecimal finalAmount;
        if (actualAmount != null) {
            BigDecimal diff = actualAmount.subtract(shouldPay).abs();
            if (actualAmount.compareTo(shouldPay) < 0) {
                throw new BusinessException("实付金额 ¥" + actualAmount.toPlainString()
                    + " 低于应收金额 ¥" + shouldPay.toPlainString()
                    + "，如需减免请走优惠流程");
            }
            if (diff.compareTo(MIN_AMOUNT) > 0 && actualAmount.compareTo(shouldPay) > 0) {
                throw new BusinessException("实付金额 ¥" + actualAmount.toPlainString()
                    + " 高于应收金额 ¥" + shouldPay.toPlainString()
                    + "，多收部分请走退款或订金抵用流程");
            }
            finalAmount = actualAmount;
        } else {
            finalAmount = shouldPay;
        }

        LambdaUpdateWrapper<BoardingOrder> uw = new LambdaUpdateWrapper<>();
        uw.eq(BoardingOrder::getId, boardingId)
          .eq(BoardingOrder::getOrderStatus, 1)
          .set(BoardingOrder::getOrderStatus, 2)
          .set(BoardingOrder::getActualEndTime, now)
          .set(BoardingOrder::getPaidAmount, finalAmount)
          .set(BoardingOrder::getTotalAmount, shouldPay);

        int affected = this.baseMapper.update(null, uw);
        if (affected == 0) {
            throw new BusinessException("离店失败，寄养单状态已变更或被其他操作抢占");
        }
        writeTrack(boardingId, TRACK_CHECK_OUT, now, "办理离店");
    }
}
