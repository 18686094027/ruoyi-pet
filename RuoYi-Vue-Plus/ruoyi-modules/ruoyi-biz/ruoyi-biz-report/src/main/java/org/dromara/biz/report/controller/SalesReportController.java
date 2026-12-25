package org.dromara.biz.report.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.dromara.biz.common.result.R;

import org.dromara.biz.common.scope.DeptStoreScope;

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



@Tag(name = "销售报表")

@RestController

@RequestMapping("/report/sales")

@RequiredArgsConstructor

public class SalesReportController {



    private final OrderMapper orderMapper;

    private final DeptStoreScope deptStoreScope;



    @Operation(summary = "销售概览")

    @SaCheckPermission("biz:report:sales:query")

    @GetMapping("/overview")

    public R<Map<String, Object>> overview(

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate,

            @RequestParam(required = false) Long storeId) {



        Map<String, Object> result = new HashMap<>();

        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(29);

        LocalDate end = endDate != null ? endDate : LocalDate.now();

        LocalDateTime startTime = start.atStartOfDay();

        LocalDateTime endTime = end.atTime(LocalTime.MAX);



        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();

        wrapper.ge(Order::getCreatedAt, startTime);

        wrapper.le(Order::getCreatedAt, endTime);

        wrapper.eq(Order::getOrderStatus, 4);

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            wrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(wrapper, Order::getStoreId);

        }



        List<Order> orders = orderMapper.selectList(wrapper);

        BigDecimal totalAmount = orders.stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        long totalOrders = orders.size();

        BigDecimal avgAmount = totalOrders > 0 ? totalAmount.divide(BigDecimal.valueOf(totalOrders), 2, java.math.RoundingMode.HALF_UP) : BigDecimal.ZERO;



        result.put("totalAmount", totalAmount);

        result.put("totalOrders", totalOrders);

        result.put("avgAmount", avgAmount);



        LocalDateTime todayStart = LocalDate.now().atStartOfDay();

        LambdaQueryWrapper<Order> todayWrapper = new LambdaQueryWrapper<>();

        todayWrapper.eq(Order::getOrderStatus, 4).ge(Order::getCreatedAt, todayStart);

        if (storeId != null) {

            todayWrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(todayWrapper, Order::getStoreId);

        }

        List<Order> todayOrders = orderMapper.selectList(todayWrapper);

        BigDecimal todayAmount = todayOrders.stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        result.put("todayAmount", todayAmount);

        result.put("todayOrderCount", todayOrders.size());



        BigDecimal yesterdayAmount = BigDecimal.ZERO;

        LocalDateTime yesterdayStart = LocalDate.now().minusDays(1).atStartOfDay();

        LocalDateTime yesterdayEnd = LocalDate.now().atStartOfDay().minusSeconds(1);

        LambdaQueryWrapper<Order> ydWrapper = new LambdaQueryWrapper<>();

        ydWrapper.eq(Order::getOrderStatus, 4).ge(Order::getCreatedAt, yesterdayStart).le(Order::getCreatedAt, yesterdayEnd);

        if (storeId != null) {

            ydWrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(ydWrapper, Order::getStoreId);

        }

        List<Order> ydOrders = orderMapper.selectList(ydWrapper);

        yesterdayAmount = ydOrders.stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        result.put("yesterdayAmount", yesterdayAmount);



        return R.ok(result);

    }



    @Operation(summary = "销售趋势(按日)")

    @SaCheckPermission("biz:report:sales:query")

    @GetMapping("/trend")

    public R<List<Map<String, Object>>> trend(

            @RequestParam(defaultValue = "30") Integer days,

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate,

            @RequestParam(required = false) Long storeId) {



        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(days - 1);

        LocalDate end = endDate != null ? endDate : LocalDate.now();



        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();

        wrapper.ge(Order::getCreatedAt, start.atStartOfDay());

        wrapper.le(Order::getCreatedAt, end.atTime(LocalTime.MAX));

        wrapper.eq(Order::getOrderStatus, 4);

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            wrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(wrapper, Order::getStoreId);

        }



        List<Order> orders = orderMapper.selectList(wrapper);

        Map<LocalDate, List<Order>> grouped = orders.stream()

                .collect(Collectors.groupingBy(o -> o.getCreatedAt().toLocalDate(), TreeMap::new, Collectors.toList()));



        List<Map<String, Object>> result = new ArrayList<>();

        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {

            Map<String, Object> dayMap = new HashMap<>();

            dayMap.put("date", d.toString());

            List<Order> dayOrders = grouped.getOrDefault(d, new ArrayList<>());

            dayMap.put("amount", dayOrders.stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));

            dayMap.put("orderCount", dayOrders.size());

            result.add(dayMap);

        }

        return R.ok(result);

    }



    @Operation(summary = "支付方式统计")

    @SaCheckPermission("biz:report:sales:checkout")

    @GetMapping({"/paytype", "/pay-method"})

    public R<List<Map<String, Object>>> paytype(

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate,

            @RequestParam(required = false) Long storeId) {



        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(29);

        LocalDate end = endDate != null ? endDate : LocalDate.now();



        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();

        wrapper.ge(Order::getCreatedAt, start.atStartOfDay());

        wrapper.le(Order::getCreatedAt, end.atTime(LocalTime.MAX));

        wrapper.eq(Order::getOrderStatus, 4);

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            wrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(wrapper, Order::getStoreId);

        }



        List<Order> orders = orderMapper.selectList(wrapper);

        Map<Integer, List<Order>> byPaytype = orders.stream()

                .filter(o -> o.getPayType() != null)

                .collect(Collectors.groupingBy(Order::getPayType));



        List<Map<String, Object>> result = new ArrayList<>();

        for (Map.Entry<Integer, List<Order>> e : byPaytype.entrySet()) {

            Map<String, Object> m = new HashMap<>();

            m.put("payMethod", e.getKey());

            m.put("payMethodName", payTypeName(e.getKey()));

            m.put("amount", e.getValue().stream().map(Order::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add));

            m.put("count", e.getValue().size());

            result.add(m);

        }

        return R.ok(result);

    }



    @Operation(summary = "热销商品TOP")

    @SaCheckPermission("biz:report:sales:query")

    @GetMapping("/product-rank")

    public R<List<Map<String, Object>>> productRank(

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

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            wrapper.eq(Order::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(wrapper, Order::getStoreId);

        }



        List<Order> orders = orderMapper.selectList(wrapper);

        List<Long> orderIds = orders.stream().map(Order::getId).collect(Collectors.toList());

        if (orderIds.isEmpty()) return R.ok(new ArrayList<>());



        return R.ok(new ArrayList<>());

    }



    private String payTypeName(Integer payType) {

        if (payType == null) return "未知";

        return switch (payType) {

            case 1 -> "微信";

            case 2 -> "支付宝";

            case 3 -> "现金";

            case 4 -> "会员卡";

            case 5 -> "其他";

            default -> "其他";

        };

    }

}
