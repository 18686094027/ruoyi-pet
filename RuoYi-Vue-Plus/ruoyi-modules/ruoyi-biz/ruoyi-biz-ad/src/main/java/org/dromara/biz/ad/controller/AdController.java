package org.dromara.biz.ad.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.ad.entity.Ad;
import org.dromara.biz.ad.entity.AdPlacement;
import org.dromara.biz.ad.entity.AdPosition;
import org.dromara.biz.ad.mapper.AdMapper;
import org.dromara.biz.ad.mapper.AdPlacementMapper;
import org.dromara.biz.ad.mapper.AdPositionMapper;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "广告管理")
@RestController
@RequestMapping("/ad")
@RequiredArgsConstructor
public class AdController {

    private final AdPositionMapper positionMapper;
    private final AdMapper adMapper;
    private final AdPlacementMapper placementMapper;
    private final DeptStoreScope deptStoreScope;

    // ========== 广告位 ==========

    @Operation(summary = "广告位列表")
    @SaCheckPermission("biz:ad:query")
    @GetMapping("/positions")
    public R<List<AdPosition>> listPositions() {
        return R.ok(positionMapper.selectList(
                new LambdaQueryWrapper<AdPosition>().eq(AdPosition::getStatus, 1).orderByAsc(AdPosition::getId)));
    }

    @Operation(summary = "广告位分页")
    @SaCheckPermission("biz:ad:query")
    @GetMapping("/positions/page")
    public R<Page<AdPosition>> pagePositions(PageQuery pageQuery) {
        return R.ok(positionMapper.selectPage(pageQuery.build(),
                new LambdaQueryWrapper<AdPosition>().orderByAsc(AdPosition::getId)));
    }

    @Operation(summary = "新增广告位")
    @SaCheckPermission("biz:ad:add")
    @PostMapping("/positions")
    public R<AdPosition> savePosition(@RequestBody AdPosition position) {
        positionMapper.insert(position);
        return R.ok(position);
    }

    @Operation(summary = "修改广告位")
    @SaCheckPermission("biz:ad:edit")
    @PutMapping("/positions")
    public R<Void> updatePosition(@RequestBody AdPosition position) {
        positionMapper.updateById(position);
        return R.ok();
    }

    @Operation(summary = "删除广告位")
    @SaCheckPermission("biz:ad:remove")
    @DeleteMapping("/positions/{id}")
    public R<Void> deletePosition(@PathVariable Long id) {
        positionMapper.deleteById(id);
        return R.ok();
    }

    // ========== 广告素材 ==========

    @Operation(summary = "广告分页")
    @SaCheckPermission("biz:ad:query")
    @GetMapping("/page")
    public R<Page<Ad>> page(PageQuery pageQuery,
                            @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<Ad> w = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isEmpty()) {
            w.like(Ad::getTitle, keyword);
        }
        w.orderByDesc(Ad::getId);
        return R.ok(adMapper.selectPage(pageQuery.build(), w));
    }

    @Operation(summary = "广告详情")
    @SaCheckPermission("biz:ad:query")
    @GetMapping("/{id}")
    public R<Ad> get(@PathVariable Long id) {
        return R.ok(adMapper.selectById(id));
    }

    @Operation(summary = "新增广告")
    @SaCheckPermission("biz:ad:add")
    @PostMapping
    public R<Ad> save(@RequestBody Ad ad) {
        adMapper.insert(ad);
        return R.ok(ad);
    }

    @Operation(summary = "修改广告")
    @SaCheckPermission("biz:ad:edit")
    @PutMapping
    public R<Void> update(@RequestBody Ad ad) {
        adMapper.updateById(ad);
        return R.ok();
    }

    @Operation(summary = "删除广告")
    @SaCheckPermission("biz:ad:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        adMapper.deleteById(id);
        placementMapper.delete(new LambdaQueryWrapper<AdPlacement>().eq(AdPlacement::getAdId, id));
        return R.ok();
    }

    // ========== 投放管理 ==========

    @Operation(summary = "投放列表（按 positionId / storeId 过滤，按当前用户权限过滤可见店铺）")
    @SaCheckPermission("biz:ad:query")
    @GetMapping("/placements")
    public R<List<AdPlacement>> listPlacements(@RequestParam(required = false) Long positionId,
                                                @RequestParam(required = false) Long storeId) {
        LambdaQueryWrapper<AdPlacement> w = new LambdaQueryWrapper<>();
        if (positionId != null) w.eq(AdPlacement::getPositionId, positionId);
        if (storeId != null) w.eq(AdPlacement::getStoreId, storeId);
        deptStoreScope.applyScope(w, AdPlacement::getStoreId);

        w.orderByAsc(AdPlacement::getSortOrder);
        return R.ok(placementMapper.selectList(w));
    }

    @Operation(summary = "批量设置投放")
    @SaCheckPermission("biz:ad:batch")
    @PostMapping("/placements/batch")
    public R<Void> batchPlacements(@RequestBody BatchPlacementReq req) {
        if (req.positionId == null) return R.fail("广告位不能为空");
        Long targetStoreId = deptStoreScope.resolveStoreId(req.storeId);

        LambdaQueryWrapper<AdPlacement> deleteWrapper = new LambdaQueryWrapper<AdPlacement>()
                .eq(AdPlacement::getPositionId, req.positionId);
        if (targetStoreId != null) {
            deleteWrapper.eq(AdPlacement::getStoreId, targetStoreId);
        } else {
            deleteWrapper.isNull(AdPlacement::getStoreId);
        }
        placementMapper.delete(deleteWrapper);

        if (req.adIds != null) {
            for (int i = 0; i < req.adIds.size(); i++) {
                AdPlacement p = new AdPlacement();
                p.setPositionId(req.positionId);
                p.setStoreId(targetStoreId);
                p.setAdId(req.adIds.get(i));
                p.setSortOrder(req.sortOrders != null && i < req.sortOrders.size() ? req.sortOrders.get(i) : i + 1);
                p.setStartTime(req.startTime);
                p.setEndTime(req.endTime);
                p.setStatus(1);
                placementMapper.insert(p);
            }
        }
        return R.ok();
    }

    @Operation(summary = "撤销投放（按权限校验）")
    @SaCheckPermission("biz:ad:remove")
    @DeleteMapping("/placements/{id}")
    public R<Void> deletePlacement(@PathVariable Long id) {
        AdPlacement p = placementMapper.selectById(id);
        if (p == null) return R.fail("投放记录不存在");
        if (p.getStoreId() == null) {
            if (!deptStoreScope.hqLevel()) return R.fail("全局投放仅总部管理员可撤销");
        } else {
            deptStoreScope.requireOwned(p.getStoreId(), "该投放记录");
        }

        placementMapper.deleteById(id);
        return R.ok();
    }

    // ========== 工作台查询（按店铺返回当前生效广告，按广告位分组） ==========

    @Operation(summary = "工作台广告（按店铺）")
    @SaCheckPermission("biz:ad:query")
    @GetMapping("/active")
    public R<Map<String, List<Map<String, Object>>>> active(@RequestParam(required = false) Long storeId) {
        Long effectiveStoreId = deptStoreScope.covers(storeId) ? storeId : deptStoreScope.currentDeptId();
        List<Map<String, Object>> list = placementMapper.selectActiveByStore(effectiveStoreId);

        Map<String, List<Map<String, Object>>> grouped = list.stream()
                .collect(Collectors.groupingBy(
                        m -> (String) m.get("positionCode"),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));
        return R.ok(grouped);
    }

    public static class BatchPlacementReq {
        public Long positionId;
        public Long storeId;
        public List<Long> adIds;
        public List<Integer> sortOrders;
        public java.time.LocalDateTime startTime;
        public java.time.LocalDateTime endTime;
    }
}
