package org.dromara.biz.marketing.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.marketing.entity.PointsRule;
import org.dromara.biz.marketing.mapper.PointsRuleMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "积分规则")
@RestController
@RequestMapping("/marketing/points-rule")
@RequiredArgsConstructor
public class PointsRuleController {

    private final PointsRuleMapper pointsRuleMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "积分规则-分页")
    @SaCheckPermission("biz:marketing:points-rule:query")
    @GetMapping("/page")
    public R<PageResult<PointsRule>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword) {
        Page<PointsRule> page = pageQuery.build();
        LambdaQueryWrapper<PointsRule> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(PointsRule::getRuleName, keyword);
        deptStoreScope.applyScope(wrapper, PointsRule::getStoreId);
        wrapper.orderByDesc(PointsRule::getCreatedAt);
        Page<PointsRule> result = pointsRuleMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "积分规则-列表")
    @SaCheckPermission("biz:marketing:points-rule:query")
    @GetMapping("/list")
    public R<List<PointsRule>> list() {
        LambdaQueryWrapper<PointsRule> wrapper = new LambdaQueryWrapper<PointsRule>()
                .eq(PointsRule::getStatus, 1).orderByDesc(PointsRule::getCreatedAt);
        deptStoreScope.applyScope(wrapper, PointsRule::getStoreId);
        return R.ok(pointsRuleMapper.selectList(wrapper));
    }

    @Operation(summary = "新增积分规则")
    @SaCheckPermission("biz:marketing:points-rule:add")
    @PostMapping
    public R<Void> save(@RequestBody PointsRule rule) {
        if (rule.getStatus() == null) rule.setStatus(1);
        rule.setStoreId(deptStoreScope.resolveStoreId(rule.getStoreId()));
        pointsRuleMapper.insert(rule);
        return R.ok();
    }

    @Operation(summary = "更新积分规则")
    @SaCheckPermission("biz:marketing:points-rule:edit")
    @PutMapping
    public R<Void> update(@RequestBody PointsRule rule) {
        PointsRule exists = pointsRuleMapper.selectById(rule.getId());
        if (exists == null) return R.fail("积分规则不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该积分规则");
        if (rule.getStoreId() != null) deptStoreScope.requireOwned(rule.getStoreId(), "目标店铺");
        pointsRuleMapper.updateById(rule);
        return R.ok();
    }

    @Operation(summary = "删除积分规则")
    @SaCheckPermission("biz:marketing:points-rule:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        PointsRule exists = pointsRuleMapper.selectById(id);
        if (exists == null) return R.fail("积分规则不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该积分规则");
        pointsRuleMapper.deleteById(id);
        return R.ok();
    }
}
