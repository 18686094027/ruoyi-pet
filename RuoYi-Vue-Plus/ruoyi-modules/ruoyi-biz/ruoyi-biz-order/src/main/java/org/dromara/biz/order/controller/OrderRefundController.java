package org.dromara.biz.order.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.commission.entity.CommissionRecord;
import org.dromara.biz.commission.mapper.CommissionRecordMapper;
import org.dromara.biz.inventory.entity.Inventory;
import org.dromara.biz.inventory.entity.StockRecord;
import org.dromara.biz.inventory.mapper.InventoryMapper;
import org.dromara.biz.inventory.mapper.StockRecordMapper;
import org.dromara.biz.member.entity.MemberCard;
import org.dromara.biz.member.entity.MemberCardUseLog;
import org.dromara.biz.member.mapper.MemberCardMapper;
import org.dromara.biz.member.mapper.MemberCardUseLogMapper;
import org.dromara.biz.member.service.MemberService;
import org.dromara.biz.order.entity.Order;
import org.dromara.biz.order.entity.OrderItem;
import org.dromara.biz.order.entity.OrderRefund;
import org.dromara.biz.order.mapper.OrderItemMapper;
import org.dromara.biz.order.mapper.OrderMapper;
import org.dromara.biz.order.mapper.OrderRefundMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "订单退款")
@RestController
@RequestMapping("/order-refund")
@RequiredArgsConstructor
public class OrderRefundController {

    private final OrderRefundMapper refundMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final InventoryMapper inventoryMapper;
    private final MemberCardMapper memberCardMapper;
    private final MemberCardUseLogMapper memberCardUseLogMapper;
    private final CommissionRecordMapper commissionRecordMapper;
    private final DeptStoreScope deptStoreScope;
    private final MemberService memberService;
    private final StockRecordMapper stockRecordMapper;

    @Operation(summary = "退款单分页查询")
    @SaCheckPermission("biz:order-refund:query")
    @GetMapping("/page")
    public R<PageResult<OrderRefund>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer refundStatus) {

        Page<OrderRefund> page = pageQuery.build();
        LambdaQueryWrapper<OrderRefund> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.and(w -> w.like(OrderRefund::getRefundNo, keyword).or().like(OrderRefund::getOrderNo, keyword));
        if (refundStatus != null) wrapper.eq(OrderRefund::getRefundStatus, refundStatus);
        deptStoreScope.applyScope(wrapper, OrderRefund::getStoreId);
        wrapper.orderByDesc(OrderRefund::getCreatedAt);

        Page<OrderRefund> result = refundMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "详情")
    @SaCheckPermission("biz:order-refund:query")
    @GetMapping("/{id}")
    public R<OrderRefund> getById(@PathVariable Long id) {
        OrderRefund refund = refundMapper.selectById(id);
        if (refund != null) deptStoreScope.requireCovered(refund.getStoreId(), "该退款单");
        return R.ok(refund);
    }

    @Operation(summary = "申请退款")
    @SaCheckPermission("biz:order-refund:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<String> apply(@RequestBody OrderRefund refund) {
        Order order = orderMapper.selectById(refund.getOrderId());
        if (order == null) throw new BusinessException("订单不存在");
        deptStoreScope.requireOwned(order.getStoreId(), "该订单");

        if (order.getPayStatus() == null || order.getPayStatus() != 1) {
            throw new BusinessException("订单未支付,不能退款");
        }

        BigDecimal maxRefund = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (refund.getRefundAmount() == null || refund.getRefundAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("退款金额必须大于0");
        }

        BigDecimal cumulative = refundMapper.selectSum(
                new LambdaQueryWrapper<OrderRefund>()
                        .eq(OrderRefund::getOrderId, order.getId())
                        .in(OrderRefund::getRefundStatus, 0, 1),
                "refund_amount");
        if (cumulative == null) cumulative = BigDecimal.ZERO;

        BigDecimal remaining = maxRefund.subtract(cumulative);
        if (refund.getRefundAmount().compareTo(remaining) > 0) {
            throw new BusinessException("退款金额不能超过剩余可退金额 ¥" + remaining.toPlainString());
        }

        if (!StringUtils.hasText(refund.getRefundNo())) refund.setRefundNo(genRefundNo());
        refund.setOrderNo(order.getOrderNo());
        refund.setMemberId(order.getMemberId());
        refund.setTotalAmount(order.getTotalAmount());
        refund.setStoreId(deptStoreScope.resolveStoreId(order.getStoreId()));
        refund.setRefundStatus(0);
        refundMapper.insert(refund);
        return R.ok(refund.getRefundNo());
    }

    @Operation(summary = "确认退款")
    @SaCheckPermission("biz:order-refund:confirm")
    @PostMapping("/{id}/confirm")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> confirm(@PathVariable Long id) {
        OrderRefund refund = refundMapper.selectById(id);
        if (refund == null) throw new BusinessException("退款单不存在");
        deptStoreScope.requireOwned(refund.getStoreId(), "该退款单");
        if (refund.getRefundStatus() != 0) throw new BusinessException("当前状态不能确认退款");

        LambdaUpdateWrapper<OrderRefund> refundUw = new LambdaUpdateWrapper<>();
        refundUw.eq(OrderRefund::getId, id)
                .eq(OrderRefund::getRefundStatus, 0)
                .set(OrderRefund::getRefundStatus, 1)
                .set(OrderRefund::getRefundTime, LocalDateTime.now());
        int affected = refundMapper.update(null, refundUw);
        if (affected == 0) {
            throw new BusinessException("退款单已被处理,请勿重复操作");
        }

        Order order = orderMapper.selectById(refund.getOrderId());
        if (order == null) throw new BusinessException("关联订单不存在,退款单数据异常");

        rollbackInventory(order, refund);
        rollbackMemberCard(order, refund);
        rollbackPoints(order, refund);
        revokeCommission(order, refund);

        BigDecimal totalRefunded = refundMapper.selectSum(
                new LambdaQueryWrapper<OrderRefund>()
                        .eq(OrderRefund::getOrderId, order.getId())
                        .eq(OrderRefund::getRefundStatus, 1),
                "refund_amount");
        if (totalRefunded == null) totalRefunded = BigDecimal.ZERO;

        BigDecimal paidAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (totalRefunded.compareTo(paidAmount) >= 0) {
            LambdaUpdateWrapper<Order> orderUw = new LambdaUpdateWrapper<>();
            orderUw.eq(Order::getId, order.getId())
                    .ne(Order::getOrderStatus, 3)
                    .set(Order::getOrderStatus, 3)
                    .set(Order::getPayStatus, 2);
            orderMapper.update(null, orderUw);
        } else if (totalRefunded.compareTo(BigDecimal.ZERO) > 0) {
            LambdaUpdateWrapper<Order> orderUw = new LambdaUpdateWrapper<>();
            orderUw.eq(Order::getId, order.getId())
                    .ne(Order::getOrderStatus, 3)
                    .set(Order::getPayStatus, 3);
            orderMapper.update(null, orderUw);
        }
        return R.ok();
    }

    private void rollbackInventory(Order order, OrderRefund refund) {
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
        if (items.isEmpty()) return;
        BigDecimal paidAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) <= 0) return;
        BigDecimal ratio = refund.getRefundAmount().divide(paidAmount, 4, RoundingMode.HALF_UP);
        for (OrderItem item : items) {
            if (item.getProductId() == null || item.getQuantity() == null || item.getQuantity() <= 0) continue;
            int rollbackQty = new BigDecimal(item.getQuantity())
                    .multiply(ratio)
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue();
            if (rollbackQty <= 0) continue;
            LambdaQueryWrapper<Inventory> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(Inventory::getProductId, item.getProductId())
                    .eq(item.getSkuId() != null, Inventory::getSkuId, item.getSkuId())
                    .orderByDesc(Inventory::getCreatedAt)
                    .last("LIMIT 1");
            Inventory inv = inventoryMapper.selectOne(queryWrapper);
            if (inv == null) continue;
            LambdaUpdateWrapper<Inventory> invUw = new LambdaUpdateWrapper<>();
            invUw.eq(Inventory::getId, inv.getId())
                    .setIncrBy(Inventory::getQuantity, rollbackQty);
            inventoryMapper.update(null, invUw);

            StockRecord record = new StockRecord();
            record.setInventoryId(inv.getId());
            record.setType(1);
            record.setQuantity(rollbackQty);
            record.setRemark("退款回滚入库 " + order.getOrderNo());
            stockRecordMapper.insert(record);
        }
    }

    private void rollbackMemberCard(Order order, OrderRefund refund) {
        List<MemberCardUseLog> useLogs = memberCardUseLogMapper.selectList(
                new LambdaQueryWrapper<MemberCardUseLog>().eq(MemberCardUseLog::getOrderId, order.getId()));
        if (useLogs.isEmpty()) return;
        BigDecimal paidAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) <= 0) return;
        BigDecimal ratio = refund.getRefundAmount().divide(paidAmount, 4, RoundingMode.HALF_UP);
        for (MemberCardUseLog log : useLogs) {
            if (log.getCardId() == null || log.getUsedTimes() == null || log.getUsedTimes() <= 0) continue;
            int rollbackTimes = new BigDecimal(log.getUsedTimes())
                    .multiply(ratio)
                    .setScale(0, RoundingMode.HALF_UP)
                    .intValue();
            if (rollbackTimes <= 0) continue;
            LambdaUpdateWrapper<MemberCard> cardUw = new LambdaUpdateWrapper<>();
            cardUw.eq(MemberCard::getId, log.getCardId())
                    .setIncrBy(MemberCard::getRemainTimes, rollbackTimes)
                    .setDecrBy(MemberCard::getUsedTimes, rollbackTimes);
            memberCardMapper.update(null, cardUw);
        }
    }

    private void rollbackPoints(Order order, OrderRefund refund) {
        if (order.getMemberId() == null) return;
        BigDecimal paidAmount = order.getPayAmount() != null ? order.getPayAmount() : order.getTotalAmount();
        if (paidAmount == null || paidAmount.compareTo(BigDecimal.ZERO) <= 0) return;
        BigDecimal pointsAmount = order.getPointsAmount();
        if (pointsAmount == null || pointsAmount.compareTo(BigDecimal.ZERO) <= 0) return;
        BigDecimal earnedPoints = pointsAmount.setScale(0, RoundingMode.HALF_UP);
        if (earnedPoints.compareTo(BigDecimal.ZERO) <= 0) return;
        BigDecimal ratio = refund.getRefundAmount().divide(paidAmount, 4, RoundingMode.HALF_UP);
        int pointsToRollback = earnedPoints.multiply(ratio)
                .setScale(0, RoundingMode.HALF_UP)
                .intValue();
        if (pointsToRollback <= 0) return;
        Long storeId = order.getStoreId() != null ? order.getStoreId() : deptStoreScope.resolveStoreId(null);
        memberService.addPoints(order.getMemberId(), storeId, pointsToRollback,
                "订单退款回滚积分, orderNo=" + order.getOrderNo());
    }

    private void revokeCommission(Order order, OrderRefund refund) {
        LambdaUpdateWrapper<CommissionRecord> commUw = new LambdaUpdateWrapper<>();
        commUw.eq(CommissionRecord::getSourceOrderId, order.getId())
                .ne(CommissionRecord::getSettleStatus, 2)
                .set(CommissionRecord::getSettleStatus, 2)
                .set(CommissionRecord::getRemark,
                        "退款撤销-" + refund.getRefundNo());
        commissionRecordMapper.update(null, commUw);
    }

    @Operation(summary = "拒绝退款")
    @SaCheckPermission("biz:order-refund:reject")
    @PostMapping("/{id}/reject")
    public R<Void> reject(@PathVariable Long id, @RequestParam(required = false) String reason) {
        OrderRefund refund = refundMapper.selectById(id);
        if (refund == null) throw new BusinessException("退款单不存在");
        deptStoreScope.requireOwned(refund.getStoreId(), "该退款单");
        if (refund.getRefundStatus() != 0) throw new BusinessException("当前状态不能拒绝");

        LambdaUpdateWrapper<OrderRefund> uw = new LambdaUpdateWrapper<>();
        uw.eq(OrderRefund::getId, id)
                .eq(OrderRefund::getRefundStatus, 0)
                .set(OrderRefund::getRefundStatus, 2)
                .set(OrderRefund::getRefundRemark, reason);
        int affected = refundMapper.update(null, uw);
        if (affected == 0) {
            throw new BusinessException("退款单已被处理,请勿重复操作");
        }
        return R.ok();
    }

    @Operation(summary = "删除退款单")
    @SaCheckPermission("biz:order-refund:remove")
    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) {
        OrderRefund refund = refundMapper.selectById(id);
        if (refund == null) throw new BusinessException("退款单不存在");
        deptStoreScope.requireOwned(refund.getStoreId(), "该退款单");
        if (refund.getRefundStatus() != 0) {
            throw new BusinessException("退款单已处理,不能删除");
        }
        LambdaUpdateWrapper<OrderRefund> uw = new LambdaUpdateWrapper<>();
        uw.eq(OrderRefund::getId, id)
                .eq(OrderRefund::getRefundStatus, 0);
        int affected = refundMapper.delete(uw);
        if (affected == 0) {
            throw new BusinessException("退款单已被处理,请勿重复操作");
        }
        return R.ok();
    }

    @Operation(summary = "退款统计")
    @SaCheckPermission("biz:order-refund:query")
    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        Map<String, Object> map = new HashMap<>();
        LambdaQueryWrapper<OrderRefund> totalWrapper = new LambdaQueryWrapper<>();
        deptStoreScope.applyScope(totalWrapper, OrderRefund::getStoreId);
        long total = refundMapper.selectCount(totalWrapper);
        LambdaQueryWrapper<OrderRefund> pendingWrapper = new LambdaQueryWrapper<OrderRefund>().eq(OrderRefund::getRefundStatus, 0);
        deptStoreScope.applyScope(pendingWrapper, OrderRefund::getStoreId);
        long pending = refundMapper.selectCount(pendingWrapper);
        LambdaQueryWrapper<OrderRefund> completedWrapper = new LambdaQueryWrapper<OrderRefund>().eq(OrderRefund::getRefundStatus, 1);
        deptStoreScope.applyScope(completedWrapper, OrderRefund::getStoreId);
        long completed = refundMapper.selectCount(completedWrapper);
        LambdaQueryWrapper<OrderRefund> sumWrapper = new LambdaQueryWrapper<OrderRefund>().eq(OrderRefund::getRefundStatus, 1);
        deptStoreScope.applyScope(sumWrapper, OrderRefund::getStoreId);
        BigDecimal refundedAmount = refundMapper.selectSum(sumWrapper, "refund_amount");
        map.put("total", total);
        map.put("pending", pending);
        map.put("completed", completed);
        map.put("refundedAmount", refundedAmount);
        return R.ok(map);
    }

    private String genRefundNo() {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
        for (int attempt = 0; attempt < 5; attempt++) {
            String date = LocalDateTime.now().format(fmt);
            int rand = ThreadLocalRandom.current().nextInt(1_000_000);
            String no = "TK" + date + String.format("%06d", rand);
            Long cnt = refundMapper.selectCount(new LambdaQueryWrapper<OrderRefund>()
                    .eq(OrderRefund::getRefundNo, no));
            if (cnt == null || cnt == 0) return no;
        }
        throw new RuntimeException("生成退款单号失败，请稍后重试");
    }
}
