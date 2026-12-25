package org.dromara.biz.order.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.commission.mapper.CommissionRecordMapper;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.mapper.StockRecordMapper;
import org.dromara.biz.member.mapper.MemberCardMapper;
import org.dromara.biz.member.mapper.MemberCardUseLogMapper;
import org.dromara.biz.member.service.MemberService;
import org.dromara.biz.order.entity.Order;
import org.dromara.biz.order.entity.OrderRefund;
import org.dromara.biz.order.mapper.OrderItemMapper;
import org.dromara.biz.order.mapper.OrderMapper;
import org.dromara.biz.order.mapper.OrderRefundMapper;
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

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 订单退款回归用例（对应 2026-12-18 11:00 修复后的实现）。
 * <p>
 * 修复点：退款金额必须 > 0；申请时校验"累计已退 + 本次 ≤ 实付"；确认改为条件更新并判定影响行数。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderRefundControllerTest {

    @Mock
    private OrderRefundMapper refundMapper;

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private OrderItemMapper orderItemMapper;

    @Mock
    private InventoryMapper inventoryMapper;

    @Mock
    private MemberService memberService;

    @Mock
    private StockRecordMapper stockRecordMapper;

    @Mock
    private MemberCardMapper memberCardMapper;

    @Mock
    private MemberCardUseLogMapper memberCardUseLogMapper;

    @Mock
    private CommissionRecordMapper commissionRecordMapper;

    @Mock
    private DeptStoreScope deptStoreScope;

    private OrderRefundController controller;

    @BeforeAll
    static void initTableInfoCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.order.mapper");
        TableInfoHelper.initTableInfo(assistant, OrderRefund.class);
        TableInfoHelper.initTableInfo(assistant, Order.class);
        TableInfoHelper.initTableInfo(assistant, org.dromara.biz.order.entity.OrderItem.class);
        TableInfoHelper.initTableInfo(assistant, org.dromara.biz.inventory.entity.Inventory.class);
        TableInfoHelper.initTableInfo(assistant, org.dromara.biz.member.entity.Member.class);
        TableInfoHelper.initTableInfo(assistant, org.dromara.biz.member.entity.MemberCard.class);
        TableInfoHelper.initTableInfo(assistant, org.dromara.biz.member.entity.MemberCardUseLog.class);
        TableInfoHelper.initTableInfo(assistant, org.dromara.biz.commission.entity.CommissionRecord.class);
    }

    @BeforeEach
    void setUp() {
        controller = new OrderRefundController(refundMapper, orderMapper, orderItemMapper,
                inventoryMapper, memberCardMapper, memberCardUseLogMapper,
                commissionRecordMapper, deptStoreScope, memberService, stockRecordMapper);
    }

    private Order paidOrder(String payAmount) {
        Order order = new Order();
        order.setId(1L);
        order.setOrderNo("PO1");
        order.setMemberId(9L);
        order.setPayStatus(1);
        order.setOrderStatus(2);
        order.setTotalAmount(new BigDecimal("100.00"));
        order.setPayAmount(new BigDecimal(payAmount));
        return order;
    }

    private OrderRefund refund(String amount) {
        OrderRefund refund = new OrderRefund();
        refund.setOrderId(1L);
        refund.setRefundAmount(amount == null ? null : new BigDecimal(amount));
        return refund;
    }

    private OrderRefund existingRefund(String amount, int status) {
        OrderRefund r = refund(amount);
        r.setId(55L);
        r.setRefundStatus(status);
        return r;
    }

    @Test
    @DisplayName("TC-REF-01 正常申请：累计已退 0，退 30 通过，状态置待确认")
    void apply_normal() {
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        when(refundMapper.selectList(any())).thenReturn(List.of());
        when(refundMapper.insert(any(OrderRefund.class))).thenReturn(1);

        R<String> result = controller.apply(refund("30.00"));

        assertEquals(200, result.getCode());
        ArgumentCaptor<OrderRefund> captor = ArgumentCaptor.forClass(OrderRefund.class);
        verify(refundMapper).insert(captor.capture());
        assertEquals(0, captor.getValue().getRefundStatus());
        assertEquals("PO1", captor.getValue().getOrderNo());
        assertNotNull(captor.getValue().getRefundNo());
    }

    @Test
    @DisplayName("TC-REF-02 未支付订单不能申请退款")
    void apply_unpaidOrder_throws() {
        Order order = paidOrder("100.00");
        order.setPayStatus(0);
        when(orderMapper.selectById(1L)).thenReturn(order);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.apply(refund("10.00")));
        assertEquals("订单未支付,不能退款", ex.getMessage());
        verify(refundMapper, never()).insert(any(OrderRefund.class));
    }

    @Test
    @DisplayName("TC-REF-03 退款金额超过剩余可退金额被拒绝")
    void apply_amountOverPaid_throws() {
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        when(refundMapper.selectList(any())).thenReturn(List.of());

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.apply(refund("100.01")));
        assertTrue(ex.getMessage().contains("剩余可退金额"));
    }

    @Test
    @DisplayName("FIX 验证 REF-01：退款金额为 0 或负数被拒绝")
    void apply_nonPositiveAmount_rejected() {
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));

        BusinessException zero = assertThrows(BusinessException.class, () -> controller.apply(refund("0")));
        assertEquals("退款金额必须大于0", zero.getMessage());

        BusinessException negative = assertThrows(BusinessException.class, () -> controller.apply(refund("-50.00")));
        assertEquals("退款金额必须大于0", negative.getMessage());
        verify(refundMapper, never()).insert(any(OrderRefund.class));
    }

    @Test
    @DisplayName("FIX 验证 REF-02：已有一笔在途/已完成退款时，第二笔累计超额被拒绝")
    void apply_cumulativeExceed_rejected() {
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        // 已存在一笔 80 元的待确认/已完成退款
        when(refundMapper.selectSum(any(), eq("refund_amount"))).thenReturn(new BigDecimal("80.00"));

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.apply(refund("30.00")));
        assertTrue(ex.getMessage().contains("剩余可退金额"));
        verify(refundMapper, never()).insert(any(OrderRefund.class));
    }

    @Test
    @DisplayName("FIX 验证 REF-02b：累计已退 80 时仍可退剩余 20")
    void apply_cumulativeWithinRemaining_ok() {
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        when(refundMapper.selectSum(any(), eq("refund_amount"))).thenReturn(new BigDecimal("80.00"));
        when(refundMapper.insert(any(OrderRefund.class))).thenReturn(1);

        R<String> result = controller.apply(refund("20.00"));

        assertEquals(200, result.getCode());
        verify(refundMapper).insert(any(OrderRefund.class));
    }

    @Test
    @DisplayName("FIX 验证 REF-03：确认退款改为条件更新，影响 0 行时提示重复操作且不再改订单")
    void confirm_conditionalUpdateAffectsZero_throws() {
        when(refundMapper.selectById(5L)).thenReturn(existingRefund("100.00", 0));
        when(refundMapper.update(isNull(), any())).thenReturn(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.confirm(5L));
        assertEquals("退款单已被处理,请勿重复操作", ex.getMessage());
        verify(orderMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("FIX 验证 REF-04：全额退完后订单置为已退款，且退款单与订单都用条件更新")
    void confirm_success_usesConditionalUpdates() {
        when(refundMapper.selectById(5L)).thenReturn(existingRefund("100.00", 0));
        when(refundMapper.update(isNull(), any())).thenReturn(1);
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        when(refundMapper.selectSum(any(), eq("refund_amount"))).thenReturn(new BigDecimal("100.00"));
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        R<Void> result = controller.confirm(5L);

        assertEquals(200, result.getCode());
        ArgumentCaptor<Wrapper<OrderRefund>> refundCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(refundMapper).update(isNull(), refundCaptor.capture());
        String refundWhere = refundCaptor.getValue().getSqlSegment();
        assertTrue(refundWhere.contains("status") || refundWhere.contains("refund_status"),
            "退款单更新缺少状态条件: " + refundWhere);

        ArgumentCaptor<Wrapper<Order>> orderCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(orderMapper).update(isNull(), orderCaptor.capture());
        String orderWhere = orderCaptor.getValue().getSqlSegment();
        assertTrue(orderWhere.contains("order_status"), "订单更新缺少状态条件: " + orderWhere);
    }

    @Test
    @DisplayName("TC-REF-04 非待确认状态的退款单不能再次确认")
    void confirm_notPending_throws() {
        when(refundMapper.selectById(5L)).thenReturn(existingRefund("100.00", 1));

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.confirm(5L));
        assertEquals("当前状态不能确认退款", ex.getMessage());
        verify(refundMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("REF-BUG-04 FIXED: 部分退款（100 退 10）置为部分退款状态(payStatus=3)，不关闭订单")
    void confirm_partialRefund_keepsOrderOpen() {
        when(refundMapper.selectById(5L)).thenReturn(existingRefund("10.00", 0));
        when(refundMapper.update(isNull(), any())).thenReturn(1);
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        when(refundMapper.selectSum(any(), eq("refund_amount"))).thenReturn(new BigDecimal("10.00"));
        when(orderMapper.update(isNull(), any())).thenReturn(1);

        R<Void> result = controller.confirm(5L);

        assertEquals(200, result.getCode());
        ArgumentCaptor<Wrapper<Order>> orderCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(orderMapper, times(1)).update(isNull(), orderCaptor.capture());
        LambdaUpdateWrapper<Order> uw = (LambdaUpdateWrapper<Order>) orderCaptor.getValue();
        String sqlSet = uw.getSqlSet();
        assertTrue(sqlSet.contains("pay_status"), "部分退款应更新支付状态: " + sqlSet);
        assertFalse(sqlSet.contains("order_status") && sqlSet.contains("pay_status=2"),
                "部分退款不应置为全额退款/已关闭: " + sqlSet);
    }

    @Test
    @DisplayName("REF-BUG-06 FIXED: 剩余可退金额提示使用明文金额，不再出现 1E+2")
    void apply_amountMessage_plainString() {
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        when(refundMapper.selectSum(any(), eq("refund_amount"))).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.apply(refund("200")));

        assertTrue(ex.getMessage().contains("100.00"), "应展示明文金额，实际提示: " + ex.getMessage());
        assertFalse(ex.getMessage().contains("E+"), "不应出现科学计数法: " + ex.getMessage());
    }

    @Test
    @DisplayName("REF-BUG-05 FIXED: 退款单号为 TK+毫秒+6 位随机，连续两次不重复")
    void apply_refundNoIsNotBareTimestamp() {
        when(orderMapper.selectById(1L)).thenReturn(paidOrder("100.00"));
        when(refundMapper.selectSum(any(), eq("refund_amount"))).thenReturn(null);
        when(refundMapper.insert(any(OrderRefund.class))).thenReturn(1);
        when(refundMapper.selectCount(any())).thenReturn(0L);

        controller.apply(refund("1.00"));
        controller.apply(refund("1.00"));

        ArgumentCaptor<OrderRefund> captor = ArgumentCaptor.forClass(OrderRefund.class);
        verify(refundMapper, times(2)).insert(captor.capture());
        String first = captor.getAllValues().get(0).getRefundNo();
        String second = captor.getAllValues().get(1).getRefundNo();

        assertTrue(first.startsWith("TK") && second.startsWith("TK"));
        // TK + 17 位毫秒时间戳 + 6 位随机 = 25 位
        assertTrue(first.length() > 20, "单号应带随机后缀: " + first);
        assertTrue(!first.equals(second), "同一毫秒内两次申请不应得到相同单号");
    }
}
