package org.dromara.biz.commission.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.biz.commission.entity.CommissionRecord;
import org.dromara.biz.commission.entity.CommissionRule;
import org.dromara.biz.commission.mapper.CommissionRecordMapper;
import org.dromara.biz.commission.mapper.CommissionRuleMapper;
import org.dromara.system.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 提成计算 Service 单元测试。
 * <p>
 * 覆盖：正常计算、四舍五入、固定金额、空值边界、配置越界、幂等性、结算查询过滤。
 */
@ExtendWith(MockitoExtension.class)
class CommissionServiceImplTest {

    @Mock
    private CommissionRuleMapper ruleMapper;

    @Mock
    private CommissionRecordMapper recordMapper;

    @Mock
    private SysUserMapper userMapper;

    @InjectMocks
    private CommissionServiceImpl commissionService;

    /**
     * LambdaQueryWrapper 依赖 MyBatis-Plus 的实体元数据缓存，
     * 纯单元测试（无 Spring 容器）需手动初始化，否则 getSqlSegment() 抛 "can not find lambda cache"。
     */
    @BeforeAll
    static void initTableInfoCache() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        assistant.setCurrentNamespace("org.dromara.biz.commission.mapper");
        TableInfoHelper.initTableInfo(assistant, CommissionRule.class);
        TableInfoHelper.initTableInfo(assistant, CommissionRecord.class);
    }

    private CommissionRule rule(BigDecimal rate, BigDecimal fixedAmount) {
        CommissionRule rule = new CommissionRule();
        rule.setStatus(1);
        rule.setItemType(1);
        rule.setRate(rate);
        rule.setFixedAmount(fixedAmount);
        return rule;
    }

    @Test
    @DisplayName("TC-COM-01 无匹配规则时提成为 0")
    void calculate_noRule_returnsZero() {
        when(ruleMapper.selectOne(any())).thenReturn(null);

        BigDecimal result = commissionService.calculateCommission(9L, new BigDecimal("199.00"), 1, 5L);

        assertEquals(0, result.compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("TC-COM-02 比例提成按两位小数四舍五入（99.99 × 5% = 5.00）")
    void calculate_rateRounding() {
        when(ruleMapper.selectOne(any())).thenReturn(rule(new BigDecimal("0.05"), null));

        BigDecimal result = commissionService.calculateCommission(9L, new BigDecimal("99.99"), 1, 5L);

        // 99.99 * 0.05 = 4.9995 -> HALF_UP 应为 5.00
        assertEquals(new BigDecimal("5.00"), result);
    }

    @Test
    @DisplayName("TC-COM-03 比例为 0 时回退到固定金额")
    void calculate_fixedAmountFallback() {
        when(ruleMapper.selectOne(any())).thenReturn(rule(BigDecimal.ZERO, new BigDecimal("8.50")));

        BigDecimal result = commissionService.calculateCommission(9L, new BigDecimal("100"), 1, 5L);

        assertEquals(new BigDecimal("8.50"), result);
    }

    @Test
    @DisplayName("TC-COM-04 订单金额为 null 时返回 0，不抛异常")
    void calculate_nullAmount_returnsZero() {
        BigDecimal result = commissionService.calculateCommission(9L, null, 1, 5L);

        assertEquals(0, result.compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("TC-COM-05 订单金额为 0 时提成为 0")
    void calculate_zeroAmount_returnsZero() {
        when(ruleMapper.selectOne(any())).thenReturn(rule(new BigDecimal("0.1"), null));

        BigDecimal result = commissionService.calculateCommission(9L, BigDecimal.ZERO, 1, 5L);

        assertEquals(0, result.compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("COM-05 FIXED: 提成比例 > 100% 的异常规则被忽略，不会产生超额提成")
    void calculate_rateOverOne_isIgnored() {
        when(ruleMapper.selectOne(any())).thenReturn(rule(new BigDecimal("1.5"), null));

        BigDecimal result = commissionService.calculateCommission(9L, new BigDecimal("100.00"), 1, null);

        assertEquals(0, result.compareTo(BigDecimal.ZERO),
            "rate > 1 应视为非法规则并跳过，实际: " + result);
    }

    @Test
    @DisplayName("缺陷复现 COM-BUG-02：itemType 为 null 时生成 item_type = null 条件，规则永不命中")
    void calculate_nullItemType_neverMatches_bug() {
        when(ruleMapper.selectOne(any())).thenReturn(null);

        BigDecimal result = commissionService.calculateCommission(9L, new BigDecimal("100.00"), null, null);

        ArgumentCaptor<LambdaQueryWrapper<CommissionRule>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(ruleMapper).selectOne(captor.capture());
        String sql = captor.getValue().getSqlSegment();

        assertEquals(0, result.compareTo(BigDecimal.ZERO));
        assertTrue(sql.contains("item_type"), "实际 SQL 片段: " + sql);
        assertTrue(captor.getValue().getParamNameValuePairs().containsValue(null),
            "item_type 以 null 作为等值条件，任何行都无法命中");
    }

    @Test
    @DisplayName("COM-BUG-03 FIXED: 同一订单重复调用只生成一条提成记录（按 orderId+userId 去重）")
    void generateCommission_duplicateOrder_isIdempotent() {
        when(ruleMapper.selectOne(any())).thenReturn(rule(new BigDecimal("0.1"), null));
        when(userMapper.selectById(any())).thenReturn(null);
        when(recordMapper.selectOne(any())).thenReturn(null).thenReturn(new CommissionRecord());

        commissionService.generateCommissionFromOrder(9L, new BigDecimal("200.00"), 1, 1001L, "PO1001");
        commissionService.generateCommissionFromOrder(9L, new BigDecimal("200.00"), 1, 1001L, "PO1001");

        // 第二次已存在同订单提成，跳过插入
        verify(recordMapper, times(1)).insert(any(CommissionRecord.class));
    }

    @Test
    @DisplayName("COM-BUG-04 FIXED: 结算查询必须过滤 settle_status=0，防止已结算记录被再次结算")
    void settlementByUser_filtersSettleStatus_fix() {
        when(recordMapper.selectList(any())).thenReturn(List.of());

        List<CommissionRecord> result = commissionService.settlementByUser(9L, "2026-12-01", "2026-12-18");

        ArgumentCaptor<LambdaQueryWrapper<CommissionRecord>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(recordMapper).selectList(captor.capture());
        String sql = captor.getValue().getSqlSegment();

        assertTrue(sql.contains("settle_status"), "结算查询必须包含 settle_status 过滤，实际 SQL: " + sql);
    }

    @Test
    @DisplayName("TC-COM-06 calculateByTimeRange 统计记录数")
    void calculateByTimeRange_countsRecords() {
        when(recordMapper.selectCount(any())).thenReturn(7L);

        int count = commissionService.calculateByTimeRange(LocalDateTime.now().minusDays(1), LocalDateTime.now());

        assertEquals(7, count);
    }
}
