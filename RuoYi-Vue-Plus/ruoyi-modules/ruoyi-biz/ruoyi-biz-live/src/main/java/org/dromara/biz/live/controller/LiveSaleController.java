package org.dromara.biz.live.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.exception.BusinessException;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "活体销售单")
@RestController
@RequestMapping("/live/sale")
@RequiredArgsConstructor
public class LiveSaleController {

    private final LiveSaleOrderMapper saleMapper;
    private final LivePetMapper livePetMapper;
    private final SysUserMapper userMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "分页查询销售单")
    @SaCheckPermission("biz:live:sale:query")
    @GetMapping("/page")
    public R<PageResult<LiveSaleOrder>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer payStatus,
            @RequestParam(required = false) Long livePetId) {

        Page<LiveSaleOrder> page = pageQuery.build();
        LambdaQueryWrapper<LiveSaleOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.and(w -> w.like(LiveSaleOrder::getOrderNo, keyword)
            .or().like(LiveSaleOrder::getPetNo, keyword)
            .or().like(LiveSaleOrder::getPetName, keyword));
        if (payStatus != null) wrapper.eq(LiveSaleOrder::getPayStatus, payStatus);
        if (livePetId != null) wrapper.eq(LiveSaleOrder::getLivePetId, livePetId);
        deptStoreScope.applyScope(wrapper, LiveSaleOrder::getStoreId);
        wrapper.orderByDesc(LiveSaleOrder::getCreatedAt);

        Page<LiveSaleOrder> result = saleMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "新增销售单")
    @SaCheckPermission("biz:live:sale:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<String> save(@RequestBody LiveSaleOrder order) {
        if (!StringUtils.hasText(order.getOrderNo())) order.setOrderNo("HT" + System.currentTimeMillis());
        if (order.getSaleDate() == null) order.setSaleDate(LocalDate.now());
        if (order.getPayStatus() == null) order.setPayStatus(0);

        LivePet pet = null;
        if (order.getLivePetId() != null) {
            pet = livePetMapper.selectById(order.getLivePetId());
        }
        if (pet != null) {
            deptStoreScope.requireOwned(pet.getStoreId(), "该活体");
            order.setStoreId(deptStoreScope.resolveStoreId(order.getStoreId() != null ? order.getStoreId() : pet.getStoreId()));
            order.setPetNo(pet.getPetNo());
            order.setPetName(pet.getPetName());
            if (order.getCostPrice() == null) order.setCostPrice(pet.getCostPrice());
            if (order.getSalePrice() == null) order.setSalePrice(pet.getSalePrice());
        }
        if (order.getStoreId() == null) order.setStoreId(deptStoreScope.resolveStoreId(null));

        Long operatorId = SecurityUtils.getUserId();
        order.setOperatorId(operatorId);
        String operatorName = null;
        if (operatorId != null) {
            SysUser user = userMapper.selectById(operatorId);
            if (user != null) operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();
        }
        order.setOperatorName(operatorName != null ? operatorName : "系统");

        if (order.getProfit() == null && order.getSalePrice() != null && order.getCostPrice() != null) {
            order.setProfit(order.getSalePrice().subtract(order.getCostPrice()));
        }

        saleMapper.insert(order);

        if (pet != null) {
            pet.setStockStatus(2);
            livePetMapper.updateById(pet);
        }
        return R.ok(order.getOrderNo());
    }

    @Operation(summary = "完成销售")
    @SaCheckPermission("biz:live:sale:finish")
    @PostMapping("/{id}/complete")
    public R<Void> complete(@PathVariable Long id) {
        LiveSaleOrder order = saleMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("销售单不存在");
        }
        deptStoreScope.requireOwned(order.getStoreId(), "该销售单");
        if (order.getPayStatus() != null && order.getPayStatus() == 1) {
            throw new BusinessException("该销售单已完成");
        }
        order.setPayStatus(1);
        if (saleMapper.updateById(order) == 0) {
            throw new BusinessException("完成销售失败，请重试");
        }
        return R.ok();
    }

    @Operation(summary = "取消销售")
    @SaCheckPermission("biz:live:sale:cancel")
    @PostMapping("/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancel(@PathVariable Long id) {
        LiveSaleOrder order = saleMapper.selectById(id);
        if (order == null) {
            throw new BusinessException("销售单不存在");
        }
        deptStoreScope.requireOwned(order.getStoreId(), "该销售单");
        if (order.getPayStatus() != null && order.getPayStatus() != 0) {
            throw new BusinessException("已支付/已完成的销售单不能取消，请走退款流程");
        }
        if (order.getLivePetId() != null) {
            LivePet pet = livePetMapper.selectById(order.getLivePetId());
            if (pet != null) {
                pet.setStockStatus(1);
                livePetMapper.updateById(pet);
            }
        }
        saleMapper.deleteById(id);
        return R.ok();
    }
}
