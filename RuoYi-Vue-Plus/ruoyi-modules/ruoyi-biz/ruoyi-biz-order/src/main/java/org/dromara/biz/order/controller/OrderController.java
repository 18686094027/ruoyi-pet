package org.dromara.biz.order.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.utils.SecurityUtils;
import org.dromara.biz.member.entity.Member;
import org.dromara.biz.member.service.MemberService;
import org.dromara.biz.order.entity.Order;
import org.dromara.biz.order.entity.OrderItem;
import org.dromara.biz.order.mapper.OrderItemMapper;
import org.dromara.biz.order.service.OrderService;
import org.dromara.biz.order.vo.OrderVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "订单管理")
@RestController
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final OrderItemMapper orderItemMapper;
    private final MemberService memberService;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "分页查询订单")
    @SaCheckPermission("biz:order:query")
    @GetMapping("/page")
    public R<PageResult<OrderVO>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) Integer orderStatus,
            @RequestParam(required = false) Integer payStatus,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {

        Page<Order> page = pageQuery.build();
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Order::getOrderNo, keyword)
                    .or().like(Order::getReceiverName, keyword)
                    .or().like(Order::getReceiverPhone, keyword));
        }
        if (memberId != null) wrapper.eq(Order::getMemberId, memberId);
        if (orderStatus != null) wrapper.eq(Order::getOrderStatus, orderStatus);
        if (payStatus != null) wrapper.eq(Order::getPayStatus, payStatus);
        if (StringUtils.hasText(startTime)) wrapper.ge(Order::getCreatedAt, startTime);
        if (StringUtils.hasText(endTime)) wrapper.le(Order::getCreatedAt, endTime);
        deptStoreScope.applyScope(wrapper, Order::getStoreId);
        wrapper.orderByDesc(Order::getCreatedAt);

        Page<Order> result = orderService.page(page, wrapper);
        List<OrderVO> voList = buildOrderVOList(result.getRecords());
        PageResult<OrderVO> pr = PageResult.of(voList, result.getTotal(), result.getCurrent(), result.getSize());
        return R.ok(pr);
    }

    @Operation(summary = "订单详情")
    @SaCheckPermission("biz:order:query")
    @GetMapping("/{id}")
    public R<OrderVO> getById(@PathVariable Long id) {
        Order o = orderService.getById(id);
        if (o == null) return R.ok(null);
        deptStoreScope.requireCovered(o.getStoreId(), "该订单");
        List<OrderVO> voList = buildOrderVOList(List.of(o));
        return R.ok(voList.get(0));
    }

    @Operation(summary = "新增订单")
    @SaCheckPermission("biz:order:add")
    @PostMapping
    public R<Void> save(@RequestBody Order order) {
        if (!StringUtils.hasText(order.getOrderNo())) {
            order.setOrderNo(generateOrderNo());
        }
        if (order.getOrderStatus() == null) order.setOrderStatus(0);
        if (order.getPayStatus() == null) order.setPayStatus(0);
        order.setStoreId(deptStoreScope.resolveStoreId(order.getStoreId()));
        orderService.save(order);
        return R.ok();
    }

    @Operation(summary = "更新订单")
    @SaCheckPermission("biz:order:edit")
    @PutMapping
    public R<Void> update(@RequestBody Order order) {
        Order exists = orderService.getById(order.getId());
        if (exists == null) throw new BusinessException("订单不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该订单");
        if (order.getStoreId() != null) deptStoreScope.requireOwned(order.getStoreId(), "目标店铺");
        orderService.updateById(order);
        return R.ok();
    }

    @Operation(summary = "删除订单")
    @SaCheckPermission("biz:order:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        if (!SecurityUtils.isSuperAdmin()) {
            throw new BusinessException("仅超级管理员可删除订单");
        }
        orderService.removeById(id);
        orderItemMapper.delete(new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, id));
        return R.ok();
    }

    private List<OrderVO> buildOrderVOList(List<Order> orders) {
        if (orders == null || orders.isEmpty()) return List.of();

        List<Long> memberIds = orders.stream().map(Order::getMemberId).filter(Objects::nonNull).filter(id -> id > 0).distinct().collect(Collectors.toList());
        Map<Long, Member> memberMap = memberIds.isEmpty() ? new HashMap<>() : memberService.listByIds(memberIds).stream()
                .collect(Collectors.toMap(Member::getId, m -> m, (a, b) -> a));

        List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());
        List<OrderItem> allItems = orderIds.isEmpty() ? List.of() : orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>().in(OrderItem::getOrderId, orderIds));
        Map<Long, List<OrderItem>> itemMap = allItems.stream().collect(Collectors.groupingBy(OrderItem::getOrderId));

        return orders.stream().map(o -> {
            OrderVO vo = new OrderVO();
            BeanUtils.copyProperties(o, vo);
            Member m = memberMap.get(o.getMemberId());
            if (m != null) {
                vo.setMemberNickname(m.getNickname());
                vo.setMemberPhone(m.getPhone());
                vo.setMemberName(m.getNickname() != null ? m.getNickname() : m.getRealName());
            }
            vo.setItems(itemMap.getOrDefault(o.getId(), List.of()));
            return vo;
        }).collect(Collectors.toList());
    }

    private String generateOrderNo() {
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String random = String.format("%04d", new Random().nextInt(10000));
        return "PO" + date + random;
    }
}
