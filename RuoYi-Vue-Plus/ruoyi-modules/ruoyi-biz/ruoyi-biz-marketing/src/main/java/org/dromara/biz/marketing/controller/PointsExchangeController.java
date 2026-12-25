package org.dromara.biz.marketing.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.marketing.entity.PointsExchange;
import org.dromara.biz.marketing.entity.PointsExchangeRecord;
import org.dromara.biz.marketing.mapper.PointsExchangeMapper;
import org.dromara.biz.marketing.mapper.PointsExchangeRecordMapper;
import org.dromara.biz.member.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "积分兑换")
@RestController
@RequestMapping("/marketing/points-exchange")
@RequiredArgsConstructor
public class PointsExchangeController {

    private final PointsExchangeMapper exchangeMapper;
    private final PointsExchangeRecordMapper exchangeRecordMapper;
    private final MemberService memberService;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "积分兑换-分页")
    @SaCheckPermission("biz:marketing:points-exchange:query")
    @GetMapping("/page")
    public R<PageResult<PointsExchange>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) Integer status) {
        Page<PointsExchange> page = pageQuery.build();
        LambdaQueryWrapper<PointsExchange> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(PointsExchange::getStatus, status);
        deptStoreScope.applyScope(wrapper, PointsExchange::getStoreId);
        wrapper.orderByDesc(PointsExchange::getPointsRequired);
        Page<PointsExchange> result = exchangeMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "积分兑换-列表")
    @SaCheckPermission("biz:marketing:points-exchange:query")
    @GetMapping("/list")
    public R<List<PointsExchange>> list(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<PointsExchange> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(PointsExchange::getStatus, status);
        deptStoreScope.applyScope(wrapper, PointsExchange::getStoreId);
        wrapper.orderByDesc(PointsExchange::getPointsRequired);
        return R.ok(exchangeMapper.selectList(wrapper));
    }

    @Operation(summary = "新增兑换商品")
    @SaCheckPermission("biz:marketing:points-exchange:add")
    @PostMapping
    public R<Void> save(@RequestBody PointsExchange exchange) {
        if (exchange.getStatus() == null) exchange.setStatus(1);
        exchange.setStoreId(deptStoreScope.resolveStoreId(exchange.getStoreId()));
        exchangeMapper.insert(exchange);
        return R.ok();
    }

    @Operation(summary = "积分兑换")
    @SaCheckPermission("biz:marketing:points-exchange:add")
    @PostMapping("/{id}/exchange")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> exchange(@PathVariable Long id, @RequestBody Map<String, Long> body) {
        Long memberId = body.get("memberId");
        if (memberId == null || memberId <= 0) throw new BusinessException("请选择会员");
        PointsExchange ex = exchangeMapper.selectById(id);
        if (ex == null) throw new BusinessException("兑换商品不存在");
        deptStoreScope.requireOwned(ex.getStoreId(), "该兑换商品");
        if (ex.getStatus() == null || ex.getStatus() != 1) throw new BusinessException("兑换商品已下架");
        if (ex.getPointsRequired() == null || ex.getPointsRequired() <= 0) throw new BusinessException("兑换商品积分配置异常");
        if (ex.getStock() != null && ex.getStock() <= 0) throw new BusinessException("兑换商品库存不足");

        memberService.deductPoints(memberId, ex.getStoreId(), ex.getPointsRequired(),
                "积分兑换：" + ex.getExchangeName());

        int rows = exchangeMapper.update(null,
                Wrappers.<PointsExchange>lambdaUpdate()
                        .eq(PointsExchange::getId, id)
                        .gt(PointsExchange::getStock, 0)
                        .setSql("stock = stock - 1")
                        .setSql("exchanged_count = IFNULL(exchanged_count, 0) + 1"));
        if (rows == 0) throw new BusinessException("兑换商品库存不足");

        PointsExchangeRecord record = new PointsExchangeRecord();
        record.setStoreId(ex.getStoreId());
        record.setMemberId(memberId);
        record.setExchangeId(id);
        record.setExchangeName(ex.getExchangeName());
        record.setPointsUsed(ex.getPointsRequired());
        record.setExchangeType(ex.getExchangeType());
        record.setProductId(ex.getProductId());
        record.setQuantity(1);
        record.setStatus(1);
        record.setRemark("积分兑换 " + ex.getExchangeName());
        exchangeRecordMapper.insert(record);
        return R.ok();
    }

    @Operation(summary = "删除兑换商品")
    @SaCheckPermission("biz:marketing:points-exchange:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        PointsExchange ex = exchangeMapper.selectById(id);
        if (ex == null) return R.fail("兑换商品不存在");
        deptStoreScope.requireOwned(ex.getStoreId(), "该兑换商品");
        exchangeMapper.deleteById(id);
        return R.ok();
    }
}
