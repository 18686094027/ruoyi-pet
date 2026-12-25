package org.dromara.biz.boarding.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.dromara.biz.boarding.entity.BoardingOrder;
import org.dromara.biz.boarding.entity.BoardingRoom;
import org.dromara.biz.boarding.mapper.BoardingOrderMapper;
import org.dromara.biz.boarding.mapper.BoardingRoomMapper;
import org.dromara.biz.boarding.mapper.BoardingTrackMapper;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.system.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 寄养计费与状态机回归用例（对应 2026-12-18 10:37 修复后的实现）。
 * <p>
 * 修复点：计费统一按秒向上取整、最低 1 个计费单位；入住/离店改为条件更新并判定影响行数；
 * 离店实付金额低于应收直接拒绝。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BoardingServiceImplTest {

    @Mock
    private BoardingRoomMapper roomMapper;

    @Mock
    private BoardingTrackMapper trackMapper;

    @Mock
    private SysUserMapper userMapper;

    @Mock
    private BoardingOrderMapper orderMapper;

    private BoardingServiceImpl service;

    @BeforeAll
    static void warmUpLambdaCache() {
        MapperBuilderAssistant assistant =
            new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.boarding.mapper.BoardingOrderMapper");
        TableInfoHelper.initTableInfo(assistant, BoardingOrder.class);
    }

    @BeforeEach
    void setUp() {
        service = spy(new BoardingServiceImpl(roomMapper, trackMapper, userMapper));
        // ServiceImpl 通过 baseMapper 执行条件更新，单测中注入 mock
        ReflectionTestUtils.setField(service, "baseMapper", orderMapper);
    }

    private BoardingRoom room(String daily, String hourly) {
        BoardingRoom room = new BoardingRoom();
        room.setId(1L);
        room.setRoomNo("A01");
        room.setDailyPrice(daily == null ? null : new BigDecimal(daily));
        room.setHourlyPrice(hourly == null ? null : new BigDecimal(hourly));
        return room;
    }

    private BoardingOrder order(int orderStatus, LocalDateTime startTime) {
        BoardingOrder order = new BoardingOrder();
        order.setId(1L);
        order.setOrderNo("JY1");
        order.setRoomId(1L);
        order.setOrderStatus(orderStatus);
        order.setStartTime(startTime);
        order.setBoardType(1);
        order.setTotalAmount(new BigDecimal("120.00"));
        return order;
    }

    // ---------------- 计费 ----------------

    @Test
    @DisplayName("TC-BOARD-01 日租：不足 1 天按 1 天计（30 分钟 → 120）")
    void calculateFee_daily_lessThanOneDay() {
        BigDecimal fee = service.calculateFee(
            LocalDateTime.of(2026, 12, 18, 10, 0),
            LocalDateTime.of(2026, 12, 18, 10, 30),
            room("120.00", "20.00"), 1);

        assertEquals(new BigDecimal("120.00"), fee);
    }

    @Test
    @DisplayName("TC-BOARD-02 日租：正好 24 小时按 1 天计")
    void calculateFee_daily_exactOneDay() {
        BigDecimal fee = service.calculateFee(
            LocalDateTime.of(2026, 12, 18, 10, 0),
            LocalDateTime.of(2026, 12, 19, 10, 0),
            room("120.00", "20.00"), 1);

        assertEquals(new BigDecimal("120.00"), fee);
    }

    @Test
    @DisplayName("TC-BOARD-03 日租：25 小时按 2 天计")
    void calculateFee_daily_overOneDay() {
        BigDecimal fee = service.calculateFee(
            LocalDateTime.of(2026, 12, 18, 10, 0),
            LocalDateTime.of(2026, 12, 19, 11, 0),
            room("120.00", "20.00"), 1);

        assertEquals(new BigDecimal("240.00"), fee);
    }

    @Test
    @DisplayName("TC-BOARD-04 小时租：2.5 小时按 3 小时计")
    void calculateFee_hourly_roundUp() {
        BigDecimal fee = service.calculateFee(
            LocalDateTime.of(2026, 12, 18, 10, 0),
            LocalDateTime.of(2026, 12, 18, 12, 30),
            room("120.00", "20.00"), 2);

        assertEquals(new BigDecimal("60.00"), fee);
    }

    @Test
    @DisplayName("BOARD-BUG-01 FIXED: 小时租 1 小时 30 秒按 2 小时计")
    void calculateFee_hourly_countsSeconds() {
        BigDecimal fee = service.calculateFee(
            LocalDateTime.of(2026, 12, 18, 10, 0, 0),
            LocalDateTime.of(2026, 12, 18, 11, 0, 30),
            room("120.00", "20.00"), 2);

        assertEquals(new BigDecimal("40.00"), fee);
    }

    @Test
    @DisplayName("BOARD-BUG-02 FIXED: 0 时长不再免费，按最低 1 个计费单位收取")
    void calculateFee_zeroDuration_chargesMinimum() {
        LocalDateTime time = LocalDateTime.of(2026, 12, 18, 10, 0);

        BigDecimal hourly = service.calculateFee(time, time, room("120.00", "20.00"), 2);
        BigDecimal daily = service.calculateFee(time, time, room("120.00", "20.00"), 1);

        assertEquals(new BigDecimal("20.00"), hourly);
        assertEquals(new BigDecimal("120.00"), daily);
    }

    @Test
    @DisplayName("TC-BOARD-05 离店早于入住时间返回 0 元")
    void calculateFee_endBeforeStart() {
        BigDecimal fee = service.calculateFee(
            LocalDateTime.of(2026, 12, 18, 10, 0),
            LocalDateTime.of(2026, 12, 18, 9, 0),
            room("120.00", "20.00"), 1);

        assertEquals(0, fee.compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("TC-BOARD-06 房型未配置价格时返回 0 元且不抛异常")
    void calculateFee_priceNotConfigured() {
        BigDecimal fee = service.calculateFee(
            LocalDateTime.of(2026, 12, 18, 10, 0),
            LocalDateTime.of(2026, 12, 19, 10, 0),
            room(null, null), 1);

        assertEquals(0, fee.compareTo(BigDecimal.ZERO));
    }

    // ---------------- 入住 ----------------

    @Test
    @DisplayName("TC-BOARD-07 已入住（status=1）不能重复办理入住")
    void checkIn_alreadyCheckedIn_throws() {
        doReturn(order(1, null)).when(service).getById(1L);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.checkIn(1L));
        assertTrue(ex.getMessage().contains("不能办理入住"));
        verify(orderMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("BOARD-BUG-03 FIXED: 并发入住被条件更新挡住，影响 0 行时抛出业务异常")
    void checkIn_conditionalUpdateAffectsZero_throws() {
        doReturn(order(0, null)).when(service).getById(1L);
        when(orderMapper.update(isNull(), any(Wrapper.class))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.checkIn(1L));
        assertEquals("入住失败，寄养单状态已变更或被其他操作抢占", ex.getMessage());
    }

    @Test
    @DisplayName("TC-BOARD-08 正常入住：条件更新带状态前置条件并回写开始时间")
    void checkIn_normal_usesConditionalUpdate() {
        doReturn(order(0, null)).when(service).getById(1L);
        when(orderMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);

        service.checkIn(1L);

        ArgumentCaptor<LambdaUpdateWrapper<BoardingOrder>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(orderMapper).update(isNull(), captor.capture());
        String where = captor.getValue().getSqlSegment();
        assertTrue(where.contains("status"), "缺少状态前置条件: " + where);
        assertTrue(captor.getValue().getSqlSet().contains("start_time"), "应回写开始时间");
    }

    // ---------------- 离店 ----------------

    @Test
    @DisplayName("TC-BOARD-09 未入住（status=0）不能直接办理离店")
    void checkOut_notCheckedIn_throws() {
        doReturn(order(0, LocalDateTime.now().minusHours(20))).when(service).getById(1L);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.checkOut(1L, new BigDecimal("100")));
        assertEquals("当前状态不能办理离店", ex.getMessage());
    }

    @Test
    @DisplayName("BOARD-BUG-04 FIXED: 实付金额低于应收金额被拒绝（0.01 元结清不再可能）")
    void checkOut_amountBelowShouldPay_rejected() {
        doReturn(order(1, LocalDateTime.now().minusHours(20))).when(service).getById(1L);
        when(roomMapper.selectById(1L)).thenReturn(room("120.00", "20.00"));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.checkOut(1L, new BigDecimal("0.01")));

        assertTrue(ex.getMessage().contains("低于应收金额"), "实际提示: " + ex.getMessage());
        verify(orderMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("BOARD-BUG-06 FIXED: 实付金额高于应收金额同样被拒绝（多收必须走退款/订金）")
    void checkOut_amountAboveShouldPay_rejected() {
        doReturn(order(1, LocalDateTime.now().minusHours(20))).when(service).getById(1L);
        when(roomMapper.selectById(1L)).thenReturn(room("120.00", "20.00"));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.checkOut(1L, new BigDecimal("121.00")));

        assertTrue(ex.getMessage().contains("高于应收金额"), "实际提示: " + ex.getMessage());
        verify(orderMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("TC-BOARD-10 实付等于应收时正常离店，写回实付与应收")
    void checkOut_normal() {
        doReturn(order(1, LocalDateTime.now().minusHours(20))).when(service).getById(1L);
        when(roomMapper.selectById(1L)).thenReturn(room("120.00", "20.00"));
        when(orderMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);

        service.checkOut(1L, new BigDecimal("120.00"));

        ArgumentCaptor<LambdaUpdateWrapper<BoardingOrder>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(orderMapper).update(isNull(), captor.capture());
        String set = captor.getValue().getSqlSet();
        assertTrue(set.contains("paid_amount") && set.contains("total_amount") && set.contains("actual_end_time"),
            "离店应回写实付/应收/实际离店时间: " + set);
        assertTrue(captor.getValue().getSqlSegment().contains("order_status"), "离店缺少状态前置条件");
    }

    @Test
    @DisplayName("BOARD-BUG-05 FIXED: 并发离店被条件更新挡住")
    void checkOut_conditionalUpdateAffectsZero_throws() {
        doReturn(order(1, LocalDateTime.now().minusHours(20))).when(service).getById(1L);
        when(roomMapper.selectById(1L)).thenReturn(room("120.00", "20.00"));
        when(orderMapper.update(isNull(), any(Wrapper.class))).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class,
            () -> service.checkOut(1L, new BigDecimal("120.00")));
        assertEquals("离店失败，寄养单状态已变更或被其他操作抢占", ex.getMessage());
    }

    @Test
    @DisplayName("TC-BOARD-11 不传实付金额时按应收金额结算")
    void checkOut_nullAmount_usesShouldPay() {
        doReturn(order(1, LocalDateTime.now().minusHours(20))).when(service).getById(1L);
        when(roomMapper.selectById(1L)).thenReturn(room("120.00", "20.00"));
        when(orderMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);

        service.checkOut(1L, null);

        ArgumentCaptor<LambdaUpdateWrapper<BoardingOrder>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(orderMapper).update(isNull(), captor.capture());
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(new BigDecimal("120.00")),
            "应按应收 120.00 结算: " + captor.getValue().getParamNameValuePairs());
    }
}
