package org.dromara.biz.commission.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.utils.DateTimeUtils;
import org.dromara.biz.commission.entity.CommissionRecord;
import org.dromara.biz.commission.entity.CommissionRule;
import org.dromara.biz.commission.mapper.CommissionRecordMapper;
import org.dromara.biz.commission.mapper.CommissionRuleMapper;
import org.dromara.biz.commission.service.CommissionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "员工提成管理")
@RestController
@RequestMapping("/commission")
@RequiredArgsConstructor
public class CommissionController {

    private final CommissionRuleMapper ruleMapper;
    private final CommissionRecordMapper recordMapper;
    private final CommissionService commissionService;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "提成规则-分页")
    @SaCheckPermission("biz:commission:query")
    @GetMapping("/rule/page")
    public R<PageResult<CommissionRule>> rulePage(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword) {
        Page<CommissionRule> page = pageQuery.build();
        LambdaQueryWrapper<CommissionRule> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(CommissionRule::getRuleName, keyword);
        deptStoreScope.applyScope(wrapper, CommissionRule::getStoreId);
        wrapper.orderByDesc(CommissionRule::getCreatedAt);
        Page<CommissionRule> result = ruleMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "提成规则-列表")
    @SaCheckPermission("biz:commission:query")
    @GetMapping("/rule/list")
    public R<java.util.List<CommissionRule>> ruleList() {
        LambdaQueryWrapper<CommissionRule> wrapper = new LambdaQueryWrapper<CommissionRule>()
                .eq(CommissionRule::getStatus, 1).orderByDesc(CommissionRule::getCreatedAt);
        deptStoreScope.applyScope(wrapper, CommissionRule::getStoreId);
        return R.ok(ruleMapper.selectList(wrapper));
    }

    @Operation(summary = "提成规则-新增")
    @SaCheckPermission("biz:commission:add")
    @PostMapping("/rule")
    public R<Void> saveRule(@RequestBody CommissionRule rule) {
        if (rule.getStatus() == null) rule.setStatus(1);
        rule.setStoreId(deptStoreScope.resolveStoreId(rule.getStoreId()));
        ruleMapper.insert(rule);
        return R.ok();
    }

    @Operation(summary = "提成规则-更新")
    @SaCheckPermission("biz:commission:edit")
    @PutMapping("/rule")
    public R<Void> updateRule(@RequestBody CommissionRule rule) {
        CommissionRule exists = ruleMapper.selectById(rule.getId());
        if (exists == null) return R.fail("提成规则不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该提成规则");
        if (rule.getStoreId() != null) deptStoreScope.requireOwned(rule.getStoreId(), "目标店铺");
        ruleMapper.updateById(rule);
        return R.ok();
    }

    @Operation(summary = "提成规则-删除")
    @SaCheckPermission("biz:commission:remove")
    @DeleteMapping("/rule/{id}")
    public R<Void> deleteRule(@PathVariable Long id) {
        CommissionRule exists = ruleMapper.selectById(id);
        if (exists == null) return R.fail("提成规则不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该提成规则");
        ruleMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "提成记录-分页")
    @SaCheckPermission("biz:commission:query")
    @GetMapping("/record/page")
    public R<PageResult<CommissionRecord>> recordPage(
            PageQuery pageQuery,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) Integer settleStatus) {
        Page<CommissionRecord> page = pageQuery.build();
        LambdaQueryWrapper<CommissionRecord> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) wrapper.eq(CommissionRecord::getUserId, userId);
        if (settleStatus != null) wrapper.eq(CommissionRecord::getSettleStatus, settleStatus);
        deptStoreScope.applyScope(wrapper, CommissionRecord::getStoreId);
        wrapper.orderByDesc(CommissionRecord::getCreatedAt);
        Page<CommissionRecord> result = recordMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "按订单计算提成")
    @SaCheckPermission("biz:commission:add")
    @PostMapping("/calc/order/{orderId}")
    public R<BigDecimal> calcByOrder(@PathVariable Long orderId) {
        BigDecimal commission = commissionService.calculateCommission(null, BigDecimal.ZERO, null, orderId);
        return R.ok(commission);
    }

    @Operation(summary = "按时间批量计算提成")
    @SaCheckPermission("biz:commission:add")
    @PostMapping("/calc/time")
    public R<Integer> calcByTime(@RequestParam(required = false) String startTime,
                                  @RequestParam(required = false) String endTime) {
        LocalDateTime start = DateTimeUtils.parseDateTime(startTime);
        LocalDateTime end = DateTimeUtils.parseDateTime(endTime);
        int count = commissionService.calculateByTimeRange(start, end);
        return R.ok(count);
    }

    @Operation(summary = "批量结算提成")
    @SaCheckPermission("biz:commission:checkout")
    @PostMapping("/settle")
    @Transactional(rollbackFor = Exception.class)
    public R<Integer> settle(@RequestBody java.util.List<Long> recordIds) {
        LocalDate today = LocalDate.now();
        int successCount = 0;
        for (Long id : recordIds) {
            CommissionRecord exists = recordMapper.selectById(id);
            if (exists == null) continue;
            deptStoreScope.requireOwned(exists.getStoreId(), "该提成记录");
            int affected = recordMapper.update(null,
                new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<CommissionRecord>()
                    .eq(CommissionRecord::getId, id)
                    .eq(CommissionRecord::getSettleStatus, 0)
                    .set(CommissionRecord::getSettleStatus, 1)
                    .set(CommissionRecord::getSettleDate, today)
            );
            if (affected > 0) successCount++;
        }
        return R.ok(successCount);
    }

    @Operation(summary = "员工提成统计")
    @SaCheckPermission("biz:commission:query")
    @GetMapping("/staff")
    public R<Map<String, Object>> staffCommission(
            @RequestParam(required = false) Long staffId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {

        LocalDate start = StringUtils.hasText(startTime) ? LocalDate.parse(startTime) : LocalDate.now().withDayOfMonth(1);
        LocalDate end = StringUtils.hasText(endTime) ? LocalDate.parse(endTime) : LocalDate.now();

        LambdaQueryWrapper<CommissionRecord> wrapper = new LambdaQueryWrapper<>();
        if (staffId != null) wrapper.eq(CommissionRecord::getUserId, staffId);
        wrapper.ge(CommissionRecord::getCreatedAt, start.atStartOfDay());
        wrapper.le(CommissionRecord::getCreatedAt, end.atTime(23, 59, 59));
        deptStoreScope.applyScope(wrapper, CommissionRecord::getStoreId);

        java.util.List<CommissionRecord> list = recordMapper.selectList(wrapper);
        Map<String, Object> result = new HashMap<>();
        BigDecimal total = list.stream().map(CommissionRecord::getCommissionAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long unsettled = list.stream().filter(r -> r.getSettleStatus() != null && r.getSettleStatus() == 0).count();
        BigDecimal unsettledAmount = list.stream().filter(r -> r.getSettleStatus() != null && r.getSettleStatus() == 0)
                .map(CommissionRecord::getCommissionAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        result.put("totalCommission", total);
        result.put("recordCount", list.size());
        result.put("unsettledCount", unsettled);
        result.put("unsettledAmount", unsettledAmount);
        result.put("records", list);
        return R.ok(result);
    }
}
