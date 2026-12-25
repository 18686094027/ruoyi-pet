package org.dromara.biz.finance.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;

import org.dromara.biz.common.entity.SysStore;
import org.dromara.biz.common.entity.StorePaymentConfig;
import org.dromara.biz.common.enums.PayType;
import org.dromara.biz.common.mapper.SysStoreMapper;
import org.dromara.biz.common.result.PageResult;

import org.dromara.biz.common.result.R;

import org.dromara.biz.common.scope.DeptStoreScope;

import org.dromara.biz.common.service.StorePaymentConfigService;
import org.dromara.biz.order.entity.Order;

import org.dromara.biz.order.service.OrderService;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.util.StringUtils;

import org.springframework.web.bind.annotation.*;



import java.math.BigDecimal;

import java.time.LocalDate;

import java.time.LocalDateTime;

import java.time.LocalTime;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;



@Tag(name = "财务统计")

@RestController

@RequestMapping("/finance")

@RequiredArgsConstructor

public class FinanceController {



    private final OrderService orderService;
    private final DeptStoreScope deptStoreScope;
    private final SysStoreMapper sysStoreMapper;
    private final StorePaymentConfigService storePaymentConfigService;



    @Operation(summary = "销售统计")

    @SaCheckPermission("biz:finance:query")

    @GetMapping("/statistics")

    public R<Map<String, Object>> statistics(

            @RequestParam(required = false) String startDate,

            @RequestParam(required = false) String endDate) {



        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(Order::getPayStatus, 1);



        LocalDateTime start;

        LocalDateTime end;

        if (StringUtils.hasText(startDate) && StringUtils.hasText(endDate)) {

            start = LocalDateTime.of(LocalDate.parse(startDate), LocalTime.MIN);

            end = LocalDateTime.of(LocalDate.parse(endDate), LocalTime.MAX);

        } else {

            LocalDate today = LocalDate.now();

            start = LocalDateTime.of(today.minusMonths(1), LocalTime.MIN);

            end = LocalDateTime.of(today, LocalTime.MAX);

        }

        wrapper.ge(Order::getPayTime, start).le(Order::getPayTime, end);

        deptStoreScope.applyScope(wrapper, Order::getStoreId);



        java.util.List<Order> orders = orderService.list(wrapper);



        BigDecimal revenue = BigDecimal.ZERO;

        int orderCount = orders.size();

        for (Order o : orders) {

            if (o.getPayAmount() != null) revenue = revenue.add(o.getPayAmount());

        }



        Map<String, Object> data = new HashMap<>();

        data.put("revenue", revenue);

        data.put("orders", orderCount);

        data.put("avgOrderAmount", orderCount > 0 ? revenue.divide(BigDecimal.valueOf(orderCount), 2, BigDecimal.ROUND_HALF_UP) : BigDecimal.ZERO);

        return R.ok(data);

    }



    @Operation(summary = "财务流水")

    @SaCheckPermission("biz:finance:query")

    @GetMapping("/flow")

    public R<PageResult<Order>> flow(

            @RequestParam(required = false) String startDate,

            @RequestParam(required = false) String endDate,

            @RequestParam(required = false) String keyword,

            PageQuery pageQuery) {



        Page<Order> page = pageQuery.build();

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(startDate) && StringUtils.hasText(endDate)) {

            LocalDateTime start = LocalDateTime.of(LocalDate.parse(startDate), LocalTime.MIN);

            LocalDateTime end = LocalDateTime.of(LocalDate.parse(endDate), LocalTime.MAX);

            wrapper.ge(Order::getPayTime, start).le(Order::getPayTime, end);

        }

        if (StringUtils.hasText(keyword)) {

            wrapper.and(w -> w.like(Order::getOrderNo, keyword)

                    .or().like(Order::getUserRemark, keyword));

        }

        deptStoreScope.applyScope(wrapper, Order::getStoreId);

        wrapper.orderByDesc(Order::getPayTime);

        Page<Order> result = orderService.page(page, wrapper);

        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));

    }

    @Operation(summary = "按店按渠道对账")
    @SaCheckPermission("biz:finance:query")
    @GetMapping("/reconciliation")
    public R<List<Map<String, Object>>> reconciliation(
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long storeId) {

        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getPayStatus, 1);
        if (StringUtils.hasText(startDate) && StringUtils.hasText(endDate)) {
            LocalDateTime start = LocalDateTime.of(LocalDate.parse(startDate), LocalTime.MIN);
            LocalDateTime end = LocalDateTime.of(LocalDate.parse(endDate), LocalTime.MAX);
            wrapper.ge(Order::getPayTime, start).le(Order::getPayTime, end);
        }
        if (storeId != null) {
            wrapper.eq(Order::getStoreId, storeId);
        }
        deptStoreScope.applyScope(wrapper, Order::getStoreId);

        List<Order> orders = orderService.list(wrapper);

        Map<String, List<Order>> grouped = orders.stream()
                .filter(o -> o.getStoreId() != null && o.getPayType() != null)
                .collect(Collectors.groupingBy(o -> o.getStoreId() + "_" + o.getPayType()));

        Set<Long> storeIds = orders.stream()
                .map(Order::getStoreId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> storeNames = new HashMap<>();
        if (!storeIds.isEmpty()) {
            List<SysStore> stores = sysStoreMapper.selectList(
                    new LambdaQueryWrapper<SysStore>().in(SysStore::getId, storeIds));
            for (SysStore s : stores) {
                storeNames.put(s.getId(), s.getStoreName());
            }
        }

        Map<String, String> mchMap = new HashMap<>();
        if (!storeIds.isEmpty()) {
            List<StorePaymentConfig> configs = storePaymentConfigService.list(
                    new LambdaQueryWrapper<StorePaymentConfig>()
                            .in(StorePaymentConfig::getStoreId, storeIds)
                            .eq(StorePaymentConfig::getStatus, 1));
            for (StorePaymentConfig c : configs) {
                mchMap.put(c.getStoreId() + "_" + c.getChannel(), c.getMchId());
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Map.Entry<String, List<Order>> entry : grouped.entrySet()) {
            String[] keys = entry.getKey().split("_");
            Long sid = Long.valueOf(keys[0]);
            Integer pt = Integer.valueOf(keys[1]);
            List<Order> group = entry.getValue();
            BigDecimal total = BigDecimal.ZERO;
            for (Order o : group) {
                if (o.getPayAmount() != null) total = total.add(o.getPayAmount());
            }
            PayType payType = PayType.getByCode(pt);
            Map<String, Object> m = new HashMap<>();
            m.put("storeId", sid);
            m.put("storeName", storeNames.get(sid));
            m.put("payType", pt);
            m.put("payTypeName", payType != null ? payType.getDesc() : "未知");
            m.put("orderCount", group.size());
            m.put("totalAmount", total);
            m.put("mchId", mchMap.get(sid + "_" + pt));
            result.add(m);
        }

        result.sort((a, b) -> {
            int c = ((Long) a.get("storeId")).compareTo((Long) b.get("storeId"));
            if (c != 0) return c;
            return ((Integer) a.get("payType")).compareTo((Integer) b.get("payType"));
        });

        return R.ok(result);
    }

}
