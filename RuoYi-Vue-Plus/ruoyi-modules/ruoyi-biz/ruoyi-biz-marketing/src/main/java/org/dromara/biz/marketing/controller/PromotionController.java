package org.dromara.biz.marketing.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.marketing.entity.PromotionActivity;
import org.dromara.biz.marketing.mapper.PromotionActivityMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "促销活动")
@RestController
@RequestMapping("/marketing/activity")
@RequiredArgsConstructor
public class PromotionController {

    private final PromotionActivityMapper activityMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "活动分页查询")
    @SaCheckPermission("biz:marketing:activity:query")
    @GetMapping("/page")
    public R<PageResult<PromotionActivity>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer activityType,
            @RequestParam(required = false) Integer status) {

        Page<PromotionActivity> page = pageQuery.build();
        LambdaQueryWrapper<PromotionActivity> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(PromotionActivity::getActivityName, keyword);
        if (activityType != null) wrapper.eq(PromotionActivity::getActivityType, activityType);
        if (status != null) wrapper.eq(PromotionActivity::getStatus, status);
        deptStoreScope.applyScope(wrapper, PromotionActivity::getStoreId);
        wrapper.orderByDesc(PromotionActivity::getCreatedAt);

        Page<PromotionActivity> result = activityMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "进行中的活动列表")
    @SaCheckPermission("biz:marketing:activity:query")
    @GetMapping("/ongoing")
    public R<List<PromotionActivity>> ongoing() {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<PromotionActivity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(PromotionActivity::getStatus, 1);
        wrapper.le(PromotionActivity::getStartTime, now);
        wrapper.ge(PromotionActivity::getEndTime, now);
        deptStoreScope.applyScope(wrapper, PromotionActivity::getStoreId);
        return R.ok(activityMapper.selectList(wrapper));
    }

    @Operation(summary = "新增活动")
    @SaCheckPermission("biz:marketing:activity:add")
    @PostMapping
    public R<Void> save(@RequestBody PromotionActivity activity) {
        if (activity.getStatus() == null) activity.setStatus(1);
        activity.setStoreId(deptStoreScope.resolveStoreId(activity.getStoreId()));
        activityMapper.insert(activity);
        return R.ok();
    }

    @Operation(summary = "更新活动")
    @SaCheckPermission("biz:marketing:activity:edit")
    @PutMapping
    public R<Void> update(@RequestBody PromotionActivity activity) {
        PromotionActivity exists = activityMapper.selectById(activity.getId());
        if (exists == null) return R.fail("活动不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该活动");
        if (activity.getStoreId() != null) deptStoreScope.requireOwned(activity.getStoreId(), "目标店铺");
        activityMapper.updateById(activity);
        return R.ok();
    }

    @Operation(summary = "删除活动")
    @SaCheckPermission("biz:marketing:activity:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        PromotionActivity exists = activityMapper.selectById(id);
        if (exists == null) return R.fail("活动不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该活动");
        activityMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "启动活动")
    @SaCheckPermission("biz:marketing:activity:start")
    @PostMapping("/{id}/start")
    public R<Void> start(@PathVariable Long id) {
        PromotionActivity activity = activityMapper.selectById(id);
        if (activity == null) throw new BusinessException("活动不存在");
        deptStoreScope.requireOwned(activity.getStoreId(), "该活动");
        if (activity.getStatus() != null && activity.getStatus() == 1) throw new BusinessException("活动已在进行中");
        activity.setStatus(1);
        if (activityMapper.updateById(activity) == 0) throw new BusinessException("操作失败，请重试");
        return R.ok();
    }

    @Operation(summary = "结束活动")
    @SaCheckPermission("biz:marketing:activity:add")
    @PostMapping("/{id}/end")
    public R<Void> end(@PathVariable Long id) {
        PromotionActivity activity = activityMapper.selectById(id);
        if (activity == null) throw new BusinessException("活动不存在");
        deptStoreScope.requireOwned(activity.getStoreId(), "该活动");
        if (activity.getStatus() != null && activity.getStatus() == 2) throw new BusinessException("活动已结束");
        activity.setStatus(2);
        if (activityMapper.updateById(activity) == 0) throw new BusinessException("操作失败，请重试");
        return R.ok();
    }
}
