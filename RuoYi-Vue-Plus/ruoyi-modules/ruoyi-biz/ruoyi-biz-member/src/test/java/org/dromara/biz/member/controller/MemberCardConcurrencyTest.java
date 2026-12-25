package org.dromara.biz.member.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.member.entity.MemberCard;
import org.dromara.biz.member.entity.MemberCardUseLog;
import org.dromara.biz.member.mapper.MemberCardMapper;
import org.dromara.biz.member.mapper.MemberCardPackageMapper;
import org.dromara.biz.member.mapper.MemberCardUseLogMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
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
 * 次卡核销并发回归：验证"条件更新 + 影响行数判定"能否把并发请求挡在 DB 之外。
 * <p>
 * 用"只允许一行被更新成功"的假 DB 模拟 MySQL 行级条件更新语义：
 * 20 个并发请求同时核销，期望 1 个成功、19 个收到"核销失败，次卡状态已变更"。
 */
@ExtendWith(MockitoExtension.class)
class MemberCardConcurrencyTest {

    private static final int THREADS = 20;

    @Mock
    private MemberCardPackageMapper cardPackageMapper;

    @Mock
    private MemberCardUseLogMapper useLogMapper;

    @BeforeAll
    static void initTableInfoCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.member.mapper");
        TableInfoHelper.initTableInfo(assistant, MemberCard.class);
        TableInfoHelper.initTableInfo(assistant, MemberCardUseLog.class);
    }

    @Test
    @DisplayName("并发核销回归：20 并发只有 1 个成功，19 个被条件更新挡住")
    void concurrentUseCard_onlyOneSucceeds() throws Exception {
        MemberCard row = new MemberCard();
        row.setId(1L);
        row.setMemberId(1L);
        row.setStoreId(7L);
        row.setTotalTimes(5);
        row.setUsedTimes(0);
        row.setRemainTimes(5);
        row.setStatus(1);
        row.setExpireDate(LocalDate.now().plusDays(30));

        MemberCardMapper mapper = mock(MemberCardMapper.class);
        // 并发读到的都是"核销前"的同一份快照，正是最坏情况
        when(mapper.selectById(1L)).thenAnswer(inv -> {
            Thread.sleep(3);
            MemberCard copy = new MemberCard();
            copy.setId(row.getId());
            copy.setMemberId(row.getMemberId());
            copy.setTotalTimes(row.getTotalTimes());
            copy.setUsedTimes(row.getUsedTimes());
            copy.setRemainTimes(row.getRemainTimes());
            copy.setStatus(row.getStatus());
            copy.setExpireDate(row.getExpireDate());
            return copy;
        });
        // 假 DB：带 version/条件语义的 UPDATE，只有第一次能命中行
        AtomicBoolean rowLocked = new AtomicBoolean(false);
        when(mapper.update(isNull(), any(Wrapper.class))).thenAnswer(inv -> {
            if (rowLocked.compareAndSet(false, true)) {
                synchronized (row) {                 // 第一次成功后行已流转，剩余次数扣减
                    row.setRemainTimes(4);
                    row.setUsedTimes(1);
                }
                return 1;
            }
            return 0;
        });
        when(useLogMapper.insert(any(MemberCardUseLog.class))).thenReturn(1);

        MemberCardController controller = new MemberCardController(cardPackageMapper, mapper, useLogMapper, mock(DeptStoreScope.class));

        AtomicInteger success = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(THREADS);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int i = 0; i < THREADS; i++) {
                pool.submit(() -> {
                    try {
                        start.await();
                        MemberCardUseLog log = new MemberCardUseLog();
                        log.setUsedTimes(1);
                        controller.useCard(1L, log);
                        success.incrementAndGet();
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

        System.out.printf("[次卡并发回归] 请求 %d，成功 %d，被拒 %d，剩余次数 %d（初始 5），超用 %d%n",
            THREADS, success.get(), rejected.get(), row.getRemainTimes(), success.get() - (5 - row.getRemainTimes()));

        assertEquals(THREADS, success.get() + rejected.get());
        assertEquals(1, success.get(), "只允许一个请求核销成功");
        assertEquals(4, row.getRemainTimes(), "剩余次数只应减少 1");
        assertEquals(0, success.get() - (5 - row.getRemainTimes()), "不允许出现超核销");
    }
}
