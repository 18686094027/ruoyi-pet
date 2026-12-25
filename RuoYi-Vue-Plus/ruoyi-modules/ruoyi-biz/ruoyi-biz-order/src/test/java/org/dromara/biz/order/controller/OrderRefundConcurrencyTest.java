package org.dromara.biz.order.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.order.entity.Order;
import org.dromara.biz.order.entity.OrderRefund;
import org.dromara.biz.order.mapper.OrderMapper;
import org.dromara.biz.order.mapper.OrderRefundMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * 退款确认并发回归：验证条件更新能把重复确认挡在 DB 之外（修复前 20 个并发会全部成功）。
 */
@ExtendWith(MockitoExtension.class)
class OrderRefundConcurrencyTest {

    private static final int THREADS = 20;

    @Mock
    private OrderMapper orderMapper;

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

    @Test
    @DisplayName("并发退款确认回归：20 并发只成功 1 次，其余提示重复操作")
    void concurrentConfirm_onlyOneSucceeds() throws Exception {
        OrderRefundMapper refundMapper = mock(OrderRefundMapper.class);
        // 全部线程读到同一份"待确认"快照 —— 最坏情况
        when(refundMapper.selectById(5L)).thenAnswer(inv -> {
            Thread.sleep(3);
            OrderRefund copy = new OrderRefund();
            copy.setId(5L);
            copy.setOrderId(1L);
            copy.setRefundAmount(new BigDecimal("100.00"));
            copy.setRefundStatus(0);
            return copy;
        });
        AtomicBoolean alreadyHandled = new AtomicBoolean(false);
        // 假 DB：WHERE status=0 的更新只有第一次命中行
        when(refundMapper.update(isNull(), any(Wrapper.class))).thenAnswer(inv ->
            alreadyHandled.compareAndSet(false, true) ? 1 : 0);

        Order paid = new Order();
        paid.setId(1L);
        paid.setOrderNo("PO1");
        paid.setPayStatus(1);
        paid.setOrderStatus(2);
        paid.setTotalAmount(new BigDecimal("100.00"));
        paid.setPayAmount(new BigDecimal("100.00"));
        when(orderMapper.selectById(1L)).thenReturn(paid);
        when(orderMapper.update(isNull(), any(Wrapper.class))).thenReturn(1);
        // 唯一成功的那一次确认后，累计已退 = 实付，订单才应被置为已退款
        when(refundMapper.selectSum(any(), any())).thenReturn(new BigDecimal("100.00"));

        OrderRefundController controller = new OrderRefundController(refundMapper, orderMapper,
                mock(org.dromara.biz.order.mapper.OrderItemMapper.class),
                mock(org.dromara.biz.inventory.mapper.InventoryMapper.class),
                mock(org.dromara.biz.member.mapper.MemberCardMapper.class),
                mock(org.dromara.biz.member.mapper.MemberCardUseLogMapper.class),
                mock(org.dromara.biz.commission.mapper.CommissionRecordMapper.class),
                mock(DeptStoreScope.class),
                mock(org.dromara.biz.member.service.MemberService.class),
                mock(org.dromara.biz.inventory.mapper.StockRecordMapper.class));

        AtomicInteger confirmed = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        controller.confirm(5L);
                        confirmed.incrementAndGet();
                    } catch (BusinessException e) {
                        rejected.incrementAndGet();
                    } catch (Exception e) {
                        rejected.incrementAndGet();
                    } finally {
                        done.countDown();
                    }
                });
            }
            start.countDown();
            assertTrue(done.await(30, TimeUnit.SECONDS), "并发任务超时");
        } finally {
            pool.shutdownNow();
        }

        System.out.printf("[退款并发回归] 请求 %d，确认成功 %d 次，被拒 %d 次，重复退款金额 %s 元%n",
            THREADS, confirmed.get(), rejected.get(),
            new BigDecimal("100.00").multiply(BigDecimal.valueOf(Math.max(0, confirmed.get() - 1))));

        assertEquals(THREADS, confirmed.get() + rejected.get());
        assertEquals(1, confirmed.get(), "同一退款单只允许被确认一次");
        assertEquals(THREADS - 1, rejected.get());
    }
}
