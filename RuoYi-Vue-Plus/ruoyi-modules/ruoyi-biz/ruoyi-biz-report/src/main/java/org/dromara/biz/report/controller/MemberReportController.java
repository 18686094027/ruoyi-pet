package org.dromara.biz.report.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.dromara.biz.common.result.R;

import org.dromara.biz.common.scope.DeptStoreScope;

import org.dromara.biz.member.entity.Member;

import org.dromara.biz.member.entity.MemberRechargeOrder;

import org.dromara.biz.member.mapper.MemberMapper;

import org.dromara.biz.member.mapper.MemberRechargeOrderMapper;

import org.dromara.biz.order.entity.Order;

import org.dromara.biz.order.mapper.OrderMapper;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;



import java.math.BigDecimal;

import java.time.LocalDate;

import java.time.LocalDateTime;

import java.time.LocalTime;

import java.util.*;

import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;



@Tag(name = "会员报表")

@RestController

@RequestMapping("/report/member")

@RequiredArgsConstructor

public class MemberReportController {



    private final MemberMapper memberMapper;

    private final MemberRechargeOrderMapper rechargeMapper;

    private final OrderMapper orderMapper;

    private final DeptStoreScope deptStoreScope;



    @Operation(summary = "会员概览")

    @SaCheckPermission("biz:report:member:query")

    @GetMapping("/overview")

    public R<Map<String, Object>> overview(@RequestParam(required = false) Long storeId) {

        Map<String, Object> result = new HashMap<>();



        LambdaQueryWrapper<Member> memberWrapper = new LambdaQueryWrapper<>();

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            memberWrapper.eq(Member::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(memberWrapper, Member::getStoreId);

        }

        long totalMembers = memberMapper.selectCount(memberWrapper);



        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        LambdaQueryWrapper<Member> newMemberWrapper = new LambdaQueryWrapper<Member>()

                .ge(Member::getCreatedAt, monthStart);

        if (storeId != null) {

            newMemberWrapper.eq(Member::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(newMemberWrapper, Member::getStoreId);

        }

        long newThisMonth = memberMapper.selectCount(newMemberWrapper);



        BigDecimal balanceAmount = rechargeMapper.selectSum(null, "balance_amount");



        LambdaQueryWrapper<Order> orderWrapper = new LambdaQueryWrapper<>();

        orderWrapper.eq(Order::getOrderStatus, 4).isNotNull(Order::getMemberId);

        if (storeId != null) {

            orderWrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(orderWrapper, Order::getStoreId);

        }

        List<Order> paidOrders = orderMapper.selectList(orderWrapper);



        Map<Long, Long> memberOrderCount = paidOrders.stream()

                .collect(Collectors.groupingBy(Order::getMemberId, Collectors.counting()));

        double avgOrderCount = memberOrderCount.isEmpty() ? 0 :

                memberOrderCount.values().stream().mapToLong(Long::longValue).average().orElse(0);



        result.put("totalMembers", totalMembers);

        result.put("newMembers", newThisMonth);

        result.put("balanceAmount", balanceAmount);

        result.put("avgOrderCount", avgOrderCount);

        return R.ok(result);

    }



    @Operation(summary = "会员充值统计")

    @SaCheckPermission("biz:report:member:query")

    @GetMapping("/recharge")

    public R<List<Map<String, Object>>> rechargeStats(

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate,

            @RequestParam(required = false) Long storeId) {



        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(29);

        LocalDate end = endDate != null ? endDate : LocalDate.now();



        LambdaQueryWrapper<MemberRechargeOrder> wrapper = new LambdaQueryWrapper<>();

        wrapper.ge(MemberRechargeOrder::getCreatedAt, start.atStartOfDay());

        wrapper.le(MemberRechargeOrder::getCreatedAt, end.atTime(LocalTime.MAX));

        wrapper.eq(MemberRechargeOrder::getPayStatus, 1);

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            wrapper.eq(MemberRechargeOrder::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(wrapper, MemberRechargeOrder::getStoreId);

        }



        List<MemberRechargeOrder> recharges = rechargeMapper.selectList(wrapper);



        Map<LocalDate, List<MemberRechargeOrder>> byDate = recharges.stream()

                .collect(Collectors.groupingBy(r -> r.getCreatedAt().toLocalDate()));



        List<Map<String, Object>> result = new ArrayList<>();

        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {

            List<MemberRechargeOrder> list = byDate.getOrDefault(d, Collections.emptyList());

            Map<String, Object> m = new HashMap<>();

            m.put("date", d.toString());

            m.put("count", list.size());

            m.put("amount", list.stream().map(MemberRechargeOrder::getRechargeAmount).reduce(BigDecimal.ZERO, BigDecimal::add));

            result.add(m);

        }

        return R.ok(result);

    }



    @Operation(summary = "RFM会员分层")

    @SaCheckPermission("biz:report:member:query")

    @GetMapping("/rfm")

    public R<List<Map<String, Object>>> rfm(@RequestParam(required = false) Long storeId) {

        LambdaQueryWrapper<Member> memberWrapper = new LambdaQueryWrapper<>();

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            memberWrapper.eq(Member::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(memberWrapper, Member::getStoreId);

        }

        List<Member> members = memberMapper.selectList(memberWrapper);



        LambdaQueryWrapper<Order> orderWrapper = new LambdaQueryWrapper<>();

        orderWrapper.eq(Order::getOrderStatus, 4).isNotNull(Order::getMemberId);

        if (storeId != null) {

            orderWrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(orderWrapper, Order::getStoreId);

        }

        List<Order> allOrders = orderMapper.selectList(orderWrapper);

        Map<Long, List<Order>> ordersByMember = allOrders.stream()

                .collect(Collectors.groupingBy(Order::getMemberId));



        LocalDateTime now = LocalDateTime.now();

        List<Map<String, Object>> result = new ArrayList<>();



        for (Member m : members) {

            List<Order> memberOrders = ordersByMember.getOrDefault(m.getId(), Collections.emptyList());

            LocalDateTime lastOrder = memberOrders.stream()

                    .map(Order::getCreatedAt)

                    .max(LocalDateTime::compareTo)

                    .orElse(m.getCreatedAt());

            long daysSince = java.time.Duration.between(lastOrder, now).toDays();

            int frequency = memberOrders.size();

            BigDecimal totalSpend = memberOrders.stream()

                    .map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);



            String level;

            if (daysSince <= 30 && frequency >= 5 && totalSpend.compareTo(new BigDecimal("1000")) > 0) {

                level = "重要价值会员";

            } else if (daysSince <= 30 && totalSpend.compareTo(new BigDecimal("500")) > 0) {

                level = "重要发展会员";

            } else if (daysSince <= 60 && frequency >= 3) {

                level = "一般价值会员";

            } else if (daysSince > 180) {

                level = "流失会员";

            } else {

                level = "普通会员";

            }



            Map<String, Object> rfm = new HashMap<>();

            rfm.put("segmentName", level);

            rfm.put("label", level);

            rfm.put("count", 0);

            rfm.put("amount", totalSpend);

            result.add(rfm);

        }



        Map<String, List<Map<String, Object>>> grouped = result.stream()

                .collect(Collectors.groupingBy(m -> (String) m.get("segmentName")));



        List<Map<String, Object>> finalResult = new ArrayList<>();

        for (Map.Entry<String, List<Map<String, Object>>> e : grouped.entrySet()) {

            Map<String, Object> g = new HashMap<>();

            g.put("segmentName", e.getKey());

            g.put("label", e.getKey());

            g.put("count", e.getValue().size());

            g.put("amount", e.getValue().stream().map(m -> (BigDecimal) m.get("amount")).reduce(BigDecimal.ZERO, BigDecimal::add));

            finalResult.add(g);

        }

        return R.ok(finalResult);

    }



    @Operation(summary = "会员消费排行")

    @SaCheckPermission("biz:report:member:query")

    @GetMapping("/consume-rank")

    public R<List<Map<String, Object>>> consumeRank(

            @RequestParam(defaultValue = "10") Integer topN,

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate,

            @RequestParam(required = false) Long storeId) {



        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(29);

        LocalDate end = endDate != null ? endDate : LocalDate.now();



        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();

        wrapper.ge(Order::getCreatedAt, start.atStartOfDay());

        wrapper.le(Order::getCreatedAt, end.atTime(LocalTime.MAX));

        wrapper.eq(Order::getOrderStatus, 4);

        wrapper.isNotNull(Order::getMemberId);

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            wrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(wrapper, Order::getStoreId);

        }



        List<Order> orders = orderMapper.selectList(wrapper);

        Map<Long, List<Order>> byMember = orders.stream()

                .collect(Collectors.groupingBy(Order::getMemberId));



        List<Map<String, Object>> result = new ArrayList<>();

        for (Map.Entry<Long, List<Order>> e : byMember.entrySet()) {

            Member member = memberMapper.selectById(e.getKey());

            if (member != null) {

                Map<String, Object> m = new HashMap<>();

                m.put("memberId", member.getId());

                m.put("memberName", member.getNickname() != null ? member.getNickname() : member.getPhone());

                m.put("orderCount", e.getValue().size());

                m.put("totalAmount", e.getValue().stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));

                result.add(m);

            }

        }



        result.sort((a, b) -> ((BigDecimal) b.get("totalAmount")).compareTo((BigDecimal) a.get("totalAmount")));

        return R.ok(result.stream().limit(topN).collect(Collectors.toList()));

    }

}
