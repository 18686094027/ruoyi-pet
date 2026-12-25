package org.dromara.biz.member.controller;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.member.entity.MemberCard;
import org.dromara.biz.member.entity.MemberCardPackage;
import org.dromara.biz.member.entity.MemberCardUseLog;
import org.dromara.biz.member.mapper.MemberCardMapper;
import org.dromara.biz.member.mapper.MemberCardPackageMapper;
import org.dromara.biz.member.mapper.MemberCardUseLogMapper;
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
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 次卡核销/购卡 Controller 回归用例（对应 2026-12-18 10:37 修复后的实现）。
 * <p>
 * 代码已改为"条件更新 + 影响行数判定"：update(id=?, status=1, remain_times >= 本次核销量)。
 * 本类验证：次数边界、状态机、负数防护、条件更新失败即拒绝、购卡必须以有效套餐为准。
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MemberCardControllerTest {

    @Mock
    private MemberCardPackageMapper cardPackageMapper;

    @Mock
    private MemberCardMapper memberCardMapper;

    @Mock
    private MemberCardUseLogMapper useLogMapper;

    @Mock
    private DeptStoreScope deptStoreScope;

    private MemberCardController controller;

    @BeforeAll
    static void initTableInfoCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.member.mapper");
        TableInfoHelper.initTableInfo(assistant, MemberCard.class);
        TableInfoHelper.initTableInfo(assistant, MemberCardPackage.class);
        TableInfoHelper.initTableInfo(assistant, MemberCardUseLog.class);
    }

    @BeforeEach
    void setUp() {
        controller = new MemberCardController(cardPackageMapper, memberCardMapper, useLogMapper, deptStoreScope);
    }

    private MemberCard card(int totalTimes, int usedTimes, int remainTimes) {
        MemberCard card = new MemberCard();
        card.setId(100L);
        card.setMemberId(1L);
        card.setStoreId(7L);
        card.setTotalTimes(totalTimes);
        card.setUsedTimes(usedTimes);
        card.setRemainTimes(remainTimes);
        card.setStatus(1);
        card.setExpireDate(LocalDate.now().plusDays(30));
        return card;
    }

    private MemberCardUseLog log(Integer usedTimes) {
        MemberCardUseLog log = new MemberCardUseLog();
        log.setUsedTimes(usedTimes);
        return log;
    }

    private void stubConditionalUpdate(int affected) {
        when(memberCardMapper.update(isNull(), any())).thenReturn(affected);
    }

    @SuppressWarnings("unchecked")
    private Wrapper<MemberCard> captureUpdateWrapper() {
        ArgumentCaptor<Wrapper<MemberCard>> captor = ArgumentCaptor.forClass(Wrapper.class);
        verify(memberCardMapper).update(isNull(), captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("TC-CARD-01 正常核销：走条件更新（status=1 且 remain_times>=本次量），并写核销日志")
    void useCard_normal_usesConditionalUpdate() {
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 0, 10));
        stubConditionalUpdate(1);

        R<Void> result = controller.useCard(100L, log(1));

        assertEquals(200, result.getCode());
        Wrapper<MemberCard> wrapper = captureUpdateWrapper();
        String where = wrapper.getSqlSegment();
        assertTrue(where.contains("status"), "缺少状态条件: " + where);
        assertTrue(where.contains("remain_times"), "缺少剩余次数条件: " + where);

        ArgumentCaptor<MemberCardUseLog> logCaptor = ArgumentCaptor.forClass(MemberCardUseLog.class);
        verify(useLogMapper).insert(logCaptor.capture());
        assertEquals(100L, logCaptor.getValue().getCardId());
        assertEquals(1L, logCaptor.getValue().getMemberId());
        assertEquals(1, logCaptor.getValue().getUsedTimes());
    }

    @Test
    @DisplayName("TC-CARD-02 剩余次数为 0 时核销被拒绝，且不触发更新")
    void useCard_noRemaining_throws() {
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 10, 0));

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.useCard(100L, log(1)));
        assertEquals("核销次数超过剩余次数", ex.getMessage());
        verify(memberCardMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("TC-CARD-03 次卡已过期时核销被拒绝")
    void useCard_expired_throws() {
        MemberCard expired = card(10, 0, 10);
        expired.setExpireDate(LocalDate.now().minusDays(1));
        when(memberCardMapper.selectById(100L)).thenReturn(expired);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.useCard(100L, log(1)));
        assertEquals("次卡已过期", ex.getMessage());
    }

    @Test
    @DisplayName("TC-CARD-04 单次核销数超过剩余次数被拒绝")
    void useCard_exceedRemaining_throws() {
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 0, 3));

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.useCard(100L, log(4)));
        assertEquals("核销次数超过剩余次数", ex.getMessage());
    }

    @Test
    @DisplayName("FIX 验证 CARD-01：核销次数传负数被拒绝，不再反向加次数")
    void useCard_negativeUsedTimes_rejected() {
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 5, 5));

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.useCard(100L, log(-2)));
        assertEquals("核销次数必须大于0", ex.getMessage());
        verify(memberCardMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("TC-CARD-05 核销次数不传时默认扣 1 次")
    void useCard_nullUsedTimes_defaultsToOne() {
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 0, 10));
        stubConditionalUpdate(1);

        controller.useCard(100L, log(null));

        ArgumentCaptor<MemberCardUseLog> logCaptor = ArgumentCaptor.forClass(MemberCardUseLog.class);
        verify(useLogMapper).insert(logCaptor.capture());
        assertEquals(1, logCaptor.getValue().getUsedTimes());
    }

    @Test
    @DisplayName("FIX 验证 CARD-04a：remainTimes 为 null 时按 0 处理，返回业务异常而非 NPE")
    void useCard_nullRemaining_throwsBusinessException() {
        MemberCard broken = card(10, 0, 0);
        broken.setRemainTimes(null);
        when(memberCardMapper.selectById(100L)).thenReturn(broken);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.useCard(100L, log(1)));
        assertEquals("核销次数超过剩余次数", ex.getMessage());
    }

    @Test
    @DisplayName("FIX 验证 CARD-04b：status 为 null 时返回业务异常而非 NPE")
    void useCard_nullStatus_throwsBusinessException() {
        MemberCard broken = card(10, 0, 10);
        broken.setStatus(null);
        when(memberCardMapper.selectById(100L)).thenReturn(broken);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.useCard(100L, log(1)));
        assertEquals("次卡状态异常", ex.getMessage());
    }

    @Test
    @DisplayName("FIX 验证 CARD-02：条件更新影响 0 行（并发已被他处核销）时拒绝并回滚，不写日志")
    void useCard_conditionalUpdateAffectsZero_throws() {
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 0, 1));
        stubConditionalUpdate(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.useCard(100L, log(1)));
        assertTrue(ex.getMessage().contains("核销失败"));
        verify(useLogMapper, never()).insert(any(MemberCardUseLog.class));
    }

    @Test
    @DisplayName("FIX 验证 CARD-05a：调整剩余次数传负数被拒绝")
    void adjust_negativeRemaining_rejected() {
        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.adjust(100L, -5, "手工调整"));
        assertEquals("剩余次数不能为负", ex.getMessage());
        verify(memberCardMapper, never()).update(isNull(), any());
    }

    @Test
    @DisplayName("FIX 验证 CARD-05b：调整后的剩余次数不得超过总次数")
    void adjust_exceedTotal_rejected() {
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 5, 5));

        BusinessException ex = assertThrows(BusinessException.class,
            () -> controller.adjust(100L, 6, "手工调整"));
        assertEquals("剩余次数不能超过总次数", ex.getMessage());
    }

    @Test
    @DisplayName("TC-CARD-06 正常调整：条件更新成功并记审计日志")
    void adjust_normal() {
        // 总次数 10、已用 2、剩余 8；调整为 7 合法（7 + 2 <= 10）
        when(memberCardMapper.selectById(100L)).thenReturn(card(10, 2, 8));
        stubConditionalUpdate(1);

        R<Void> result = controller.adjust(100L, 7, "补次数");

        assertEquals(200, result.getCode());
        ArgumentCaptor<MemberCardUseLog> logCaptor = ArgumentCaptor.forClass(MemberCardUseLog.class);
        verify(useLogMapper).insert(logCaptor.capture());
        assertTrue(logCaptor.getValue().getRemark().contains("8 → 7"));
    }

    @Test
    @DisplayName("FIX 验证 CARD-03a：购卡不传套餐时直接拒绝")
    void purchase_noPackage_rejected() {
        MemberCard request = new MemberCard();
        request.setMemberId(1L);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.purchase(request));
        assertEquals("购卡必须指定有效套餐", ex.getMessage());
        verify(memberCardMapper, never()).insert(any(MemberCard.class));
    }

    @Test
    @DisplayName("FIX 验证 CARD-03b：套餐不存在时拒绝，不再按前端传值建卡")
    void purchase_missingPackage_rejected() {
        MemberCard request = new MemberCard();
        request.setCardPackageId(999L);
        request.setTotalTimes(999);
        request.setPurchasePrice(BigDecimal.valueOf(0.01));
        when(cardPackageMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.purchase(request));
        assertTrue(ex.getMessage().contains("套餐不存在"));
        verify(memberCardMapper, never()).insert(any(MemberCard.class));
    }

    @Test
    @DisplayName("FIX 验证 CARD-03c：套餐已下架时拒绝购买")
    void purchase_offlinePackage_rejected() {
        MemberCard request = new MemberCard();
        request.setCardPackageId(10L);
        MemberCardPackage pkg = new MemberCardPackage();
        pkg.setId(10L);
        pkg.setStatus(0);
        when(cardPackageMapper.selectById(10L)).thenReturn(pkg);

        BusinessException ex = assertThrows(BusinessException.class, () -> controller.purchase(request));
        assertEquals("套餐已下架,不能购买", ex.getMessage());
    }

    @Test
    @DisplayName("TC-CARD-07 正常购卡：次数/售价/有效期一律取套餐配置，忽略客户端传值")
    void purchase_fromPackage_usesPackageValues() {
        MemberCard request = new MemberCard();
        request.setCardPackageId(10L);
        request.setMemberId(1L);
        request.setTotalTimes(999);                                 // 前端伪造，应被覆盖
        request.setPurchasePrice(BigDecimal.valueOf(0.01));         // 前端伪造，应被覆盖
        MemberCardPackage pkg = new MemberCardPackage();
        pkg.setId(10L);
        pkg.setCardName("10 次洗护卡");
        pkg.setCardType(1);
        pkg.setTotalTimes(10);
        pkg.setSalePrice(new BigDecimal("1980.00"));
        pkg.setValidDays(365);
        pkg.setStatus(1);
        when(cardPackageMapper.selectById(10L)).thenReturn(pkg);

        controller.purchase(request);

        ArgumentCaptor<MemberCard> captor = ArgumentCaptor.forClass(MemberCard.class);
        verify(memberCardMapper).insert(captor.capture());
        MemberCard saved = captor.getValue();
        assertEquals(10, saved.getTotalTimes());
        assertEquals(10, saved.getRemainTimes());
        assertEquals(0, saved.getUsedTimes());
        assertEquals(new BigDecimal("1980.00"), saved.getPurchasePrice());
        assertEquals(LocalDate.now().plusDays(365), saved.getExpireDate());
        assertEquals("10 次洗护卡", saved.getCardName());
    }
}
