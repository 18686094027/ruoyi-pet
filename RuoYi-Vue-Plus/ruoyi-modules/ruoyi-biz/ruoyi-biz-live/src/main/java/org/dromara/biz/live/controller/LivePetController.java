package org.dromara.biz.live.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.biz.live.entity.LivePet;
import org.dromara.biz.live.entity.LiveSaleOrder;
import org.dromara.biz.live.mapper.LivePetMapper;
import org.dromara.biz.live.mapper.LiveSaleOrderMapper;
import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "活体销售管理")
@RestController
@RequestMapping("/live/pet")
@RequiredArgsConstructor
public class LivePetController {

    private final LivePetMapper livePetMapper;
    private final LiveSaleOrderMapper saleOrderMapper;
    private final SysUserMapper userMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "分页查询活体")
    @SaCheckPermission("biz:live:pet:query")
    @GetMapping("/page")
    public R<PageResult<LivePet>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer petType,
            @RequestParam(required = false) Integer stockStatus,
            @RequestParam(required = false) Long storeId) {

        Page<LivePet> page = pageQuery.build();
        LambdaQueryWrapper<LivePet> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.and(w -> w.like(LivePet::getPetNo, keyword).or().like(LivePet::getPetName, keyword).or().like(LivePet::getBreed, keyword));
        if (petType != null) wrapper.eq(LivePet::getPetType, petType);
        if (stockStatus != null) wrapper.eq(LivePet::getStockStatus, stockStatus);
        if (storeId != null) wrapper.eq(LivePet::getStoreId, storeId);
        deptStoreScope.applyScope(wrapper, LivePet::getStoreId);
        wrapper.orderByDesc(LivePet::getCreatedAt);

        Page<LivePet> result = livePetMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "在售活体列表")
    @SaCheckPermission("biz:live:pet:query")
    @GetMapping("/on-sale")
    public R<java.util.List<LivePet>> onSale() {
        LambdaQueryWrapper<LivePet> wrapper = new LambdaQueryWrapper<LivePet>()
                .eq(LivePet::getStockStatus, 1).orderByDesc(LivePet::getCreatedAt);
        deptStoreScope.applyScope(wrapper, LivePet::getStoreId);
        return R.ok(livePetMapper.selectList(wrapper));
    }

    @Operation(summary = "详情")
    @SaCheckPermission("biz:live:pet:query")
    @GetMapping("/{id}")
    public R<LivePet> getById(@PathVariable Long id) {
        LivePet livePet = livePetMapper.selectById(id);
        if (livePet != null) deptStoreScope.requireCovered(livePet.getStoreId(), "该活体");
        return R.ok(livePet);
    }

    @Operation(summary = "新增活体")
    @SaCheckPermission("biz:live:pet:add")
    @PostMapping
    public R<Void> save(@RequestBody LivePet livePet) {
        livePet.setStoreId(deptStoreScope.resolveStoreId(livePet.getStoreId()));
        if (livePet.getStockStatus() == null) livePet.setStockStatus(1);
        livePetMapper.insert(livePet);
        return R.ok();
    }

    @Operation(summary = "更新")
    @SaCheckPermission("biz:live:pet:edit")
    @PutMapping
    public R<Void> update(@RequestBody LivePet livePet) {
        LivePet exists = livePetMapper.selectById(livePet.getId());
        if (exists == null) throw new BusinessException("活体不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该活体");
        if (livePet.getStoreId() != null) deptStoreScope.requireOwned(livePet.getStoreId(), "目标店铺");
        livePetMapper.updateById(livePet);
        return R.ok();
    }

    @Operation(summary = "删除")
    @SaCheckPermission("biz:live:pet:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        LivePet exists = livePetMapper.selectById(id);
        if (exists == null) throw new BusinessException("活体不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该活体");
        livePetMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "活体销售 - 生成销售单")
    @SaCheckPermission("biz:live:pet:add")
    @PostMapping("/{id}/sell")
    @Transactional(rollbackFor = Exception.class)
    public R<String> sell(@PathVariable Long id, @RequestBody LiveSaleOrder order) {
        LivePet livePet = livePetMapper.selectById(id);
        if (livePet == null) return R.fail("活体不存在");
        deptStoreScope.requireOwned(livePet.getStoreId(), "该活体");
        if (livePet.getStockStatus() != null && livePet.getStockStatus() != 1) {
            return R.fail("该活体已售出或下架");
        }

        if (!StringUtils.hasText(order.getOrderNo())) order.setOrderNo("HT" + System.currentTimeMillis());
        if (order.getSalePrice() == null) order.setSalePrice(livePet.getSalePrice());
        order.setLivePetId(id);
        order.setStoreId(deptStoreScope.resolveStoreId(livePet.getStoreId()));
        order.setPetNo(livePet.getPetNo());
        order.setPetName(livePet.getPetName());
        order.setCostPrice(livePet.getCostPrice());
        order.setProfit(order.getSalePrice().subtract(livePet.getCostPrice() != null ? livePet.getCostPrice() : BigDecimal.ZERO));
        if (order.getPayStatus() == null) order.setPayStatus(1);
        Long operatorId = SecurityUtils.getUserId();
        order.setOperatorId(operatorId);
        String operatorName = null;
        if (operatorId != null) {
            SysUser user = userMapper.selectById(operatorId);
            if (user != null) operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();
        }
        order.setOperatorName(operatorName != null ? operatorName : "系统");
        saleOrderMapper.insert(order);

        livePet.setStockStatus(2);
        livePetMapper.updateById(livePet);
        return R.ok(order.getOrderNo());
    }

    @Operation(summary = "销售单列表")
    @SaCheckPermission("biz:live:pet:query")
    @GetMapping("/sale-orders")
    public R<PageResult<LiveSaleOrder>> saleOrders(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword) {
        Page<LiveSaleOrder> page = pageQuery.build();
        LambdaQueryWrapper<LiveSaleOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(LiveSaleOrder::getOrderNo, keyword);
        deptStoreScope.applyScope(wrapper, LiveSaleOrder::getStoreId);
        wrapper.orderByDesc(LiveSaleOrder::getCreatedAt);
        Page<LiveSaleOrder> result = saleOrderMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "活体入库统计")
    @SaCheckPermission("biz:live:pet:query")
    @GetMapping("/stats")
    public R<java.util.Map<String, Object>> stats() {
        java.util.Map<String, Object> map = new java.util.HashMap<>();
        LambdaQueryWrapper<LivePet> totalWrapper = new LambdaQueryWrapper<>();
        deptStoreScope.applyScope(totalWrapper, LivePet::getStoreId);
        long total = livePetMapper.selectCount(totalWrapper);
        LambdaQueryWrapper<LivePet> onSaleWrapper = new LambdaQueryWrapper<LivePet>().eq(LivePet::getStockStatus, 1);
        deptStoreScope.applyScope(onSaleWrapper, LivePet::getStoreId);
        long onSale = livePetMapper.selectCount(onSaleWrapper);
        LambdaQueryWrapper<LivePet> soldWrapper = new LambdaQueryWrapper<LivePet>().eq(LivePet::getStockStatus, 2);
        deptStoreScope.applyScope(soldWrapper, LivePet::getStoreId);
        long sold = livePetMapper.selectCount(soldWrapper);
        LambdaQueryWrapper<LivePet> sickWrapper = new LambdaQueryWrapper<LivePet>().eq(LivePet::getHealthStatus, 3);
        deptStoreScope.applyScope(sickWrapper, LivePet::getStoreId);
        long sick = livePetMapper.selectCount(sickWrapper);
        map.put("total", total);
        map.put("onSale", onSale);
        map.put("sold", sold);
        map.put("sick", sick);
        return R.ok(map);
    }
}
