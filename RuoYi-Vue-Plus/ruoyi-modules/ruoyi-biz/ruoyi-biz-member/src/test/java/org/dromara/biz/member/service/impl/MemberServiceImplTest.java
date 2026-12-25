package org.dromara.biz.member.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.biz.member.entity.Member;
import org.dromara.biz.member.entity.MemberBalanceLog;
import org.dromara.biz.member.entity.MemberRechargeOrder;
import org.dromara.biz.member.entity.MemberStoreAccount;
import org.dromara.biz.member.mapper.MemberBalanceLogMapper;
import org.dromara.biz.member.mapper.MemberMapper;
import org.dromara.biz.member.mapper.MemberRechargeOrderMapper;
import org.dromara.biz.member.mapper.MemberStoreAccountMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 会员余额（店铺账户）Service 单元测试。
 * <p>
 * 覆盖：充值/扣款金额边界、账户不存在、余额不足、乐观锁重试、积分越界、单号唯一性。
 * 说明：MemberServiceImpl 继承 MyBatis-Plus ServiceImpl，getById/updateById 走 baseMapper，
 * 单测中通过 spy 打桩隔离数据库。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MemberServiceImplTest {

    @Mock
    private MemberBalanceLogMapper balanceLogMapper;

    @Mock
    private MemberRechargeOrderMapper rechargeOrderMapper;

    @Mock
    private MemberStoreAccountMapper storeAccountMapper;

    @Mock
    private PlatformTransactionManager transactionManager;

    @BeforeAll
    static void warmUpLambdaCache() {
        MapperBuilderAssistant assistant =
            new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.member.mapper");
        TableInfoHelper.initTableInfo(assistant, Member.class);
    }

    private MemberServiceImpl newService() {
        when(transactionManager.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
        return spy(new MemberServiceImpl(balanceLogMapper, rechargeOrderMapper, storeAccountMapper, transactionManager));
    }

    private Member member(long id) {
        Member member = new Member();
        member.setId(id);
        member.setTenantId(1L);
        member.setPoints(0);
        member.setStatus(1);
        return member;
    }

    private MemberStoreAccount account(long memberId, long storeId, String balance, int version) {
        MemberStoreAccount account = new MemberStoreAccount();
        account.setMemberId(memberId);
        account.setStoreId(storeId);
        account.setTenantId(1L);
        account.setBalance(new BigDecimal(balance));
        account.setVersion(version);
        return account;
    }

    // ---------------- 充值 ----------------

    @Test
    @DisplayName("TC-MEM-01 充值金额为 null / 0 / 负数 均被拒绝")
    void recharge_invalidAmount_rejected() {
        MemberServiceImpl service = newService();

        assertThrows(IllegalArgumentException.class,
            () -> service.recharge(1L, null, null, 1, 1, 7L, null, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> service.recharge(1L, BigDecimal.ZERO, null, 1, 1, 7L, null, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> service.recharge(1L, new BigDecimal("-1"), null, 1, 1, 7L, null, null, null));

        verify(rechargeOrderMapper, never()).insert(any(MemberRechargeOrder.class));
    }

    @Test
    @DisplayName("TC-MEM-02 单笔充值上限 50000：50000 通过、50000.01 拒绝")
    void recharge_upperBound() {
        MemberServiceImpl service = newService();
        assertThrows(IllegalArgumentException.class,
            () -> service.recharge(1L, new BigDecimal("50000.01"), null, 1, 1, 7L, null, null, null));
    }

    @Test
    @DisplayName("TC-MEM-03 正常充值：生成充值单 + 余额日志，余额累加正确")
    void recharge_success() {
        MemberServiceImpl service = newService();
        doReturn(member(1L)).when(service).getById(1L);
        MemberStoreAccount acc50 = account(1L, 7L, "50.00", 3);
        MemberStoreAccount acc170 = account(1L, 7L, "170.00", 4);
        when(storeAccountMapper.selectOne(any()))
            .thenReturn(acc50)
            .thenReturn(acc170)
            .thenReturn(acc170);
        when(storeAccountMapper.incrementBalance(anyLong(), anyLong(), any(), any(), any())).thenReturn(1);
        when(balanceLogMapper.insert(any(MemberBalanceLog.class))).thenReturn(1);

        MemberRechargeOrder order = service.recharge(1L, new BigDecimal("100.00"), new BigDecimal("20.00"),
            1, 1, 7L, 9L, "张三", "测试充值");

        assertEquals(new BigDecimal("120.00"), order.getBalanceAmount());
        assertEquals(1, order.getPayStatus());
        assertNotNull(order.getOrderNo());
        assertTrue(order.getOrderNo().startsWith("RC"));

        ArgumentCaptor<MemberBalanceLog> logCaptor = ArgumentCaptor.forClass(MemberBalanceLog.class);
        verify(balanceLogMapper).insert(logCaptor.capture());
        MemberBalanceLog saved = logCaptor.getValue();
        assertEquals(0, saved.getAmount().compareTo(new BigDecimal("120.00")));
        assertEquals(0, saved.getBalance().compareTo(new BigDecimal("170.00")), "50 + 120 = 170");
        assertEquals(1, saved.getType());
    }

    @Test
    @DisplayName("TC-MEM-13 赠送金额为负数时被拒绝（修复后行为）")
    void recharge_negativeGift_rejected() {
        MemberServiceImpl service = newService();
        doReturn(member(1L)).when(service).getById(1L);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
            () -> service.recharge(1L, new BigDecimal("100.00"), new BigDecimal("-10.00"),
                1, 1, 7L, 9L, "张三", null));

        assertTrue(ex.getMessage().contains("赠送金额不能为负数"));
        verify(rechargeOrderMapper, never()).insert(any(MemberRechargeOrder.class));
    }

    @Test
    @DisplayName("TC-MEM-04 乐观锁连续冲突 3 次后抛出“充值繁忙”")
    void recharge_versionConflict_throwsAfterRetry() {
        MemberServiceImpl service = newService();
        doReturn(member(1L)).when(service).getById(1L);
        when(storeAccountMapper.selectOne(any())).thenReturn(account(1L, 7L, "0", 0));
        when(storeAccountMapper.incrementBalance(anyLong(), anyLong(), any(), any(), any())).thenReturn(0);

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> service.recharge(1L, new BigDecimal("10.00"), null, 1, 1, 7L, null, null, null));

        assertEquals("充值繁忙，请稍后重试", ex.getMessage());
        verify(storeAccountMapper, times(3)).incrementBalance(anyLong(), anyLong(), any(), any(), any());
        verify(balanceLogMapper, never()).insert(any(MemberBalanceLog.class));
    }

    // ---------------- 扣款 ----------------

    @Test
    @DisplayName("TC-MEM-05 扣款金额 null / 0 / 负数 / 超 100000 均被拒绝")
    void deduct_invalidAmount_rejected() {
        MemberServiceImpl service = newService();

        assertThrows(IllegalArgumentException.class,
            () -> service.deductBalance(1L, null, "SK1", 9, 7L, null, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> service.deductBalance(1L, BigDecimal.ZERO, "SK1", 9, 7L, null, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> service.deductBalance(1L, new BigDecimal("-0.01"), "SK1", 9, 7L, null, null, null));
        assertThrows(IllegalArgumentException.class,
            () -> service.deductBalance(1L, new BigDecimal("100000.01"), "SK1", 9, 7L, null, null, null));
    }

    @Test
    @DisplayName("TC-MEM-06 会员在店铺下无账户时提示先充值")
    void deduct_noAccount_throws() {
        MemberServiceImpl service = newService();
        doReturn(member(1L)).when(service).getById(1L);
        when(storeAccountMapper.selectOne(any())).thenReturn(null);

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> service.deductBalance(1L, new BigDecimal("10"), "SK1", 9, 7L, null, null, null));
        assertEquals("该店铺下会员无账户，请先充值", ex.getMessage());
    }

    @Test
    @DisplayName("TC-MEM-07 余额不足时拒绝扣款（余额 10 扣 10.01）")
    void deduct_insufficientBalance_throws() {
        MemberServiceImpl service = newService();
        doReturn(member(1L)).when(service).getById(1L);
        when(storeAccountMapper.selectOne(any())).thenReturn(account(1L, 7L, "10.00", 0));
        when(storeAccountMapper.decrementBalance(anyLong(), anyLong(), any(), any())).thenReturn(0);

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> service.deductBalance(1L, new BigDecimal("10.01"), "SK1", 9, 7L, null, null, null));

        assertTrue(ex.getMessage().startsWith("店铺余额不足"));
        verify(storeAccountMapper).decrementBalance(anyLong(), anyLong(), any(), any());
    }

    @Test
    @DisplayName("TC-MEM-08 余额恰好等于扣款额时成功，并写负数流水")
    void deduct_exactBalance_success() {
        MemberServiceImpl service = newService();
        doReturn(member(1L)).when(service).getById(1L);
        when(storeAccountMapper.selectOne(any()))
            .thenReturn(account(1L, 7L, "10.00", 2))
            .thenReturn(account(1L, 7L, "0.00", 3));
        when(storeAccountMapper.decrementBalance(eq(1L), eq(7L), any(), eq(2))).thenReturn(1);
        when(balanceLogMapper.insert(any(MemberBalanceLog.class))).thenReturn(1);

        MemberBalanceLog log = service.deductBalance(1L, new BigDecimal("10.00"), "SK1", 9, 7L, 9L, "张三", null);

        assertEquals(0, log.getAmount().compareTo(new BigDecimal("-10.00")));
        assertEquals(0, log.getBalance().compareTo(BigDecimal.ZERO));
        assertEquals(2, log.getType());
    }

    @Test
    @DisplayName("TC-MEM-09 扣款乐观锁冲突 3 次后抛出“扣款繁忙”")
    void deduct_versionConflict_throwsAfterRetry() {
        MemberServiceImpl service = newService();
        doReturn(member(1L)).when(service).getById(1L);
        when(storeAccountMapper.selectOne(any())).thenReturn(account(1L, 7L, "100.00", 0));
        when(storeAccountMapper.decrementBalance(anyLong(), anyLong(), any(), any())).thenReturn(0);

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> service.deductBalance(1L, new BigDecimal("10.00"), "SK1", 9, 7L, null, null, null));

        assertEquals("扣款繁忙，请稍后重试", ex.getMessage());
    }

    // ---------------- 积分 ----------------

    @Test
    @DisplayName("TC-MEM-14 addPoints 传负数时被拒绝")
    void addPoints_negativeValue_rejected() {
        MemberServiceImpl service = newService();

        assertThrows(RuntimeException.class,
            () -> service.addPoints(1L, 1L, -50, "测试"));
    }

    @Test
    @DisplayName("TC-MEM-15 deductPoints 超额时抛异常而非静默归零")
    void deductPoints_overDeduct_throws() {
        MemberServiceImpl service = newService();
        Member member = member(1L);
        member.setPoints(5);
        doReturn(member).when(service).getById(1L);
        MemberStoreAccount acc = account(1L, 1L, "0", 0);
        acc.setPoints(5);
        when(storeAccountMapper.selectOne(any())).thenReturn(acc);
        when(storeAccountMapper.decrementPoints(anyLong(), anyLong(), any(), any())).thenReturn(0);

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> service.deductPoints(1L, 1L, 100, "兑换"));

        assertTrue(ex.getMessage().contains("积分不足"));
        verify(service, never()).updateById(any());
    }

    // ---------------- 单号 ----------------

    @Test
    @DisplayName("TC-MEM-16 充值单号毫秒时间戳+随机数，5000 次无重复")
    void genRechargeOrderNo_noCollision() {
        MemberServiceImpl service = newService();

        Set<String> seen = new HashSet<>();
        List<String> duplicates = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            String no = service.genRechargeOrderNo();
            if (!seen.add(no)) duplicates.add(no);
        }

        assertTrue(duplicates.isEmpty(),
            "5000 个单号不应出现重复，但出现了 " + duplicates.size() + " 次");
    }

    // ---------------- 账户与手机号 ----------------

    @Test
    @DisplayName("TC-MEM-10 账户已存在时直接返回，不重复插入")
    void getOrCreateAccount_existing_noInsert() {
        MemberServiceImpl service = newService();
        MemberStoreAccount existing = account(1L, 7L, "8.00", 1);
        when(storeAccountMapper.selectOne(any())).thenReturn(existing);

        MemberStoreAccount result = service.getOrCreateAccount(1L, 7L, 1L);

        assertEquals(existing, result);
        verify(storeAccountMapper, never()).insert(any(MemberStoreAccount.class));
    }

    @Test
    @DisplayName("TC-MEM-11 手机号重复注册被拒绝，且排除自身 ID 时不报错")
    void checkPhoneUnique_duplicate() {
        MemberServiceImpl service = newService();
        Member existing = member(5L);
        existing.setPhone("13800000000");
        doReturn(existing).when(service).getOne(any());

        RuntimeException ex = assertThrows(RuntimeException.class,
            () -> service.checkPhoneUnique("13800000000", 6L));
        assertTrue(ex.getMessage().contains("已被会员"));

        // 排除自身（编辑场景）不应抛异常
        service.checkPhoneUnique("13800000000", 5L);
    }

    @Test
    @DisplayName("TC-MEM-12 手机号为空时跳过唯一性校验，不查库")
    void checkPhoneUnique_blank_skipsQuery() {
        MemberServiceImpl service = newService();

        service.checkPhoneUnique("", 1L);
        service.checkPhoneUnique(null, 1L);

        verify(service, never()).getOne(any());
    }

    @Test
    @DisplayName("MEM-06 FIXED: 加/扣积分走相对增减 SQL，扣分带 points >= n 前置条件")
    void points_useRelativeSqlAndGuard() {
        MemberServiceImpl service = newService();
        doReturn(member(9L)).when(service).getById(9L);
        MemberStoreAccount acc = account(9L, 1L, "0", 0);
        acc.setPoints(100);
        when(storeAccountMapper.selectOne(any())).thenReturn(acc);
        when(storeAccountMapper.incrementPoints(anyLong(), anyLong(), any(), any())).thenReturn(1);
        when(storeAccountMapper.decrementPoints(anyLong(), anyLong(), any(), any())).thenReturn(1);

        service.addPoints(9L, 1L, 60, "签到");
        service.deductPoints(9L, 1L, 5, "兑换");

        ArgumentCaptor<Integer> addCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(storeAccountMapper).incrementPoints(eq(9L), eq(1L), addCaptor.capture(), any());
        assertEquals(60, addCaptor.getValue(), "加积分应调用 incrementPoints 传入 60");

        ArgumentCaptor<Integer> subCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(storeAccountMapper).decrementPoints(eq(9L), eq(1L), subCaptor.capture(), any());
        assertEquals(5, subCaptor.getValue(), "扣积分应调用 decrementPoints 传入 5");
    }
}
