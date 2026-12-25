package org.dromara.biz.cashier.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import org.dromara.biz.common.result.R;

import org.dromara.biz.common.scope.DeptStoreScope;

import org.dromara.biz.member.entity.Member;

import org.dromara.biz.member.service.MemberService;

import org.dromara.biz.order.entity.Order;

import org.dromara.biz.order.service.OrderService;

import org.dromara.biz.product.entity.Product;

import org.dromara.biz.product.service.ProductService;

import org.dromara.biz.inventory.entity.Inventory;

import org.dromara.biz.inventory.service.InventoryService;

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



@Tag(name = "收银台仪表盘")

@RestController("cashierDashboardController")

@RequestMapping("/cashier/dashboard")

@RequiredArgsConstructor

public class DashboardController {



    private final MemberService memberService;

    private final OrderService orderService;

    private final ProductService productService;

    private final InventoryService inventoryService;

    private final DeptStoreScope deptStoreScope;



    @Operation(summary = "仪表盘概览统计")

    @SaCheckPermission("biz:cashier:dashboard:query")

    @GetMapping("/stats")

    public R<Map<String, Object>> stats() {

        Map<String, Object> data = new HashMap<>();



        LocalDateTime todayStart = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);

        LocalDateTime todayEnd = LocalDateTime.of(LocalDate.now(), LocalTime.MAX);

        LocalDateTime monthStart = LocalDateTime.of(LocalDate.now().withDayOfMonth(1), LocalTime.MIN);



        LambdaQueryWrapper<Order> todayOrderWrapper = new LambdaQueryWrapper<>();
        todayOrderWrapper.eq(Order::getPayStatus, 1).ge(Order::getPayTime, todayStart).le(Order::getPayTime, todayEnd);
        deptStoreScope.applyScope(todayOrderWrapper, Order::getStoreId);
        BigDecimal todayRevenue = orderService.list(todayOrderWrapper).stream()
                .map(Order::getPayAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
        data.put("todayRevenue", todayRevenue);

        LambdaQueryWrapper<Member> newMemberWrapper = new LambdaQueryWrapper<>();
        newMemberWrapper.ge(Member::getCreatedAt, todayStart);
        deptStoreScope.applyScope(newMemberWrapper, Member::getStoreId);
        data.put("newMembers", memberService.count(newMemberWrapper));

        LambdaQueryWrapper<Order> monthOrderWrapper = new LambdaQueryWrapper<>();
        monthOrderWrapper.ge(Order::getCreatedAt, monthStart);
        deptStoreScope.applyScope(monthOrderWrapper, Order::getStoreId);
        data.put("monthOrders", orderService.count(monthOrderWrapper));

        LambdaQueryWrapper<Inventory> stockWrapper = new LambdaQueryWrapper<>();
        deptStoreScope.applyScopeViaParent(stockWrapper, "warehouse", "warehouse_id");
        data.put("totalStock", inventoryService.count(stockWrapper));

        LambdaQueryWrapper<Member> memberAllWrapper = new LambdaQueryWrapper<>();
        deptStoreScope.applyScope(memberAllWrapper, Member::getStoreId);
        data.put("totalMembers", memberService.count(memberAllWrapper));

        LambdaQueryWrapper<Product> productWrapper = new LambdaQueryWrapper<>();
        deptStoreScope.applyScope(productWrapper, Product::getStoreId);
        data.put("totalProducts", productService.count(productWrapper));



        return R.ok(data);

    }



    @Operation(summary = "最近订单")

    @SaCheckPermission("biz:cashier:dashboard:query")

    @GetMapping("/recent-orders")

    public R<List<Map<String, Object>>> recentOrders() {

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        deptStoreScope.applyScope(wrapper, Order::getStoreId);
        wrapper.orderByDesc(Order::getCreatedAt).last("limit 8");

        List<Order> orders = orderService.list(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();

        for (Order o : orders) {

            Map<String, Object> m = new HashMap<>();

            m.put("orderNo", o.getOrderNo());

            m.put("amount", o.getPayAmount());

            m.put("status", o.getOrderStatus());

            m.put("createTime", o.getCreatedAt());

            result.add(m);

        }

        return R.ok(result);

    }



    @Operation(summary = "销售趋势")

    @SaCheckPermission("biz:cashier:dashboard:query")

    @GetMapping("/sales-trend")

    public R<List<Map<String, Object>>> salesTrend(@RequestParam(defaultValue = "7") Integer days) {

        List<Map<String, Object>> result = new ArrayList<>();

        LocalDate today = LocalDate.now();

        for (int i = days - 1; i >= 0; i--) {

            LocalDate d = today.minusDays(i);

            LocalDateTime start = LocalDateTime.of(d, LocalTime.MIN);

            LocalDateTime end = LocalDateTime.of(d, LocalTime.MAX);



            LambdaQueryWrapper<Order> w = new LambdaQueryWrapper<>();
            w.eq(Order::getPayStatus, 1).ge(Order::getPayTime, start).le(Order::getPayTime, end);
            deptStoreScope.applyScope(w, Order::getStoreId);

            List<Order> dayOrders = orderService.list(w);

            BigDecimal revenue = dayOrders.stream().map(Order::getPayAmount).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);



            Map<String, Object> item = new HashMap<>();

            item.put("date", d.toString());

            item.put("revenue", revenue);

            item.put("orders", dayOrders.size());

            result.add(item);

        }

        return R.ok(result);

    }



    @Operation(summary = "待办提醒")

    @SaCheckPermission("biz:cashier:dashboard:query")

    @GetMapping("/todos")

    public R<List<Map<String, Object>>> todos() {

        List<Map<String, Object>> result = new ArrayList<>();



        LambdaQueryWrapper<Inventory> warningWrapper = new LambdaQueryWrapper<>();
        warningWrapper.apply("quantity <= warning_qty");
        deptStoreScope.applyScopeViaParent(warningWrapper, "warehouse", "warehouse_id");

        long warningCount = inventoryService.count(warningWrapper);

        if (warningCount > 0) {

            Map<String, Object> m = new HashMap<>();

            m.put("title", "库存预警");

            m.put("desc", "有商品库存低于预警值，需及时补货");

            m.put("count", warningCount);

            result.add(m);

        }



        LambdaQueryWrapper<Order> pendingWrapper = new LambdaQueryWrapper<>();
        pendingWrapper.eq(Order::getPayStatus, 0);
        deptStoreScope.applyScope(pendingWrapper, Order::getStoreId);

        long pendingCount = orderService.count(pendingWrapper);

        if (pendingCount > 0) {

            Map<String, Object> m = new HashMap<>();

            m.put("title", "待支付订单");

            m.put("desc", "有订单等待客户支付");

            m.put("count", pendingCount);

            result.add(m);

        }



        if (result.isEmpty()) {

            Map<String, Object> m = new HashMap<>();

            m.put("title", "系统正常");

            m.put("desc", "暂无待处理事项");

            m.put("count", 0);

            result.add(m);

        }

        return R.ok(result);

    }

}
