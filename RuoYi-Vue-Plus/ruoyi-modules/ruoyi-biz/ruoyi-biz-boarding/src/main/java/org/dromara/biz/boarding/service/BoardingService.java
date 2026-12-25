package org.dromara.biz.boarding.service;

import com.baomidou.mybatisplus.spring.service.IService;
import org.dromara.biz.boarding.entity.BoardingOrder;
import org.dromara.biz.boarding.entity.BoardingRoom;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface BoardingService extends IService<BoardingOrder> {

    BigDecimal calculateFee(LocalDateTime startTime, LocalDateTime endTime, BoardingRoom room, Integer boardType);

    void checkIn(Long boardingId);

    void checkOut(Long boardingId, BigDecimal actualAmount);
}
