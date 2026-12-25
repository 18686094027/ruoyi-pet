package org.dromara.biz.report.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import org.dromara.biz.common.result.R;

import org.dromara.biz.common.scope.DeptStoreScope;

import org.dromara.biz.commission.entity.CommissionRecord;

import org.dromara.biz.commission.mapper.CommissionRecordMapper;

import org.dromara.biz.service.entity.PetServiceOrder;

import org.dromara.biz.service.mapper.PetServiceOrderMapper;

import org.dromara.system.domain.SysUser;

import org.dromara.system.mapper.SysUserMapper;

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



@Tag(name = "员工业绩报表")

@RestController

@RequestMapping("/report/staff")

@RequiredArgsConstructor

public class StaffReportController {



    private final PetServiceOrderMapper serviceOrderMapper;

    private final CommissionRecordMapper commissionMapper;

    private final SysUserMapper userMapper;

    private final DeptStoreScope deptStoreScope;



    @Operation(summary = "员工业绩排行")

    @SaCheckPermission("biz:report:staff:query")

    @GetMapping("/performance")

    public R<List<Map<String, Object>>> performance(

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate,

            @RequestParam(required = false) Long storeId,

            @RequestParam(defaultValue = "sales") String rankType,

            @RequestParam(defaultValue = "10") Integer topN) {



        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(29);

        LocalDate end = endDate != null ? endDate : LocalDate.now();

        LocalDateTime startTime = start.atStartOfDay();

        LocalDateTime endTime = end.atTime(LocalTime.MAX);



        LambdaQueryWrapper<PetServiceOrder> serviceWrapper = new LambdaQueryWrapper<>();

        serviceWrapper.ge(PetServiceOrder::getCreatedAt, startTime).le(PetServiceOrder::getCreatedAt, endTime);

        serviceWrapper.in(PetServiceOrder::getStatus, 3, 4);

        if (storeId != null) {

            deptStoreScope.requireCovered(storeId, "目标店铺");

            serviceWrapper.eq(PetServiceOrder::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(serviceWrapper, PetServiceOrder::getStoreId);

        }

        List<PetServiceOrder> serviceOrders = serviceOrderMapper.selectList(serviceWrapper);



        Map<Long, List<PetServiceOrder>> byStaff = serviceOrders.stream()

                .filter(o -> o.getStaffId() != null)

                .collect(Collectors.groupingBy(PetServiceOrder::getStaffId));



        LambdaQueryWrapper<CommissionRecord> crWrapper = new LambdaQueryWrapper<>();

        crWrapper.ge(CommissionRecord::getCreatedAt, startTime).le(CommissionRecord::getCreatedAt, endTime);

        if (storeId != null) {

            crWrapper.eq(CommissionRecord::getStoreId, storeId);

        } else {

            deptStoreScope.applyScope(crWrapper, CommissionRecord::getStoreId);

        }

        List<CommissionRecord> commissions = commissionMapper.selectList(crWrapper);

        Map<Long, List<CommissionRecord>> byUserId = commissions.stream()

                .collect(Collectors.groupingBy(CommissionRecord::getUserId));



        Set<Long> allUserIds = new HashSet<>();

        allUserIds.addAll(byStaff.keySet());

        allUserIds.addAll(byUserId.keySet());



        List<Map<String, Object>> result = new ArrayList<>();

        for (Long userId : allUserIds) {

            SysUser user = userMapper.selectById(userId);

            if (user == null) continue;



            List<PetServiceOrder> services = byStaff.getOrDefault(userId, Collections.emptyList());

            BigDecimal serviceAmount = services.stream().map(PetServiceOrder::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add);



            BigDecimal commission = byUserId.getOrDefault(userId, Collections.emptyList()).stream()

                    .map(CommissionRecord::getCommissionAmount).reduce(BigDecimal.ZERO, BigDecimal::add);



            int orderCount = services.size();



            Map<String, Object> m = new HashMap<>();

            m.put("staffId", userId);

            m.put("staffName", user.getNickName() != null ? user.getNickName() : user.getUserName());

            m.put("position", user.getUserType() != null ? "技师" : "");

            m.put("orderCount", orderCount);

            m.put("salesAmount", serviceAmount);

            m.put("commission", commission);

            m.put("avgAmount", orderCount > 0 ? serviceAmount.divide(BigDecimal.valueOf(orderCount), 2, java.math.RoundingMode.HALF_UP) : BigDecimal.ZERO);

            result.add(m);

        }



        result.sort((a, b) -> {

            BigDecimal va = rankType.equals("count") ? BigDecimal.valueOf((Integer) a.get("orderCount"))

                    : rankType.equals("commission") ? (BigDecimal) a.get("commission") : (BigDecimal) a.get("salesAmount");

            BigDecimal vb = rankType.equals("count") ? BigDecimal.valueOf((Integer) b.get("orderCount"))

                    : rankType.equals("commission") ? (BigDecimal) b.get("commission") : (BigDecimal) b.get("salesAmount");

            return vb.compareTo(va);

        });



        return R.ok(result.stream().limit(topN).collect(Collectors.toList()));

    }



    @Operation(summary = "个人业绩详情")

    @SaCheckPermission("biz:report:staff:query")

    @GetMapping("/personal")

    public R<Map<String, Object>> personal(

            @RequestParam Long userId,

            @RequestParam(required = false) LocalDate startDate,

            @RequestParam(required = false) LocalDate endDate) {



        LocalDate start = startDate != null ? startDate : LocalDate.now().minusDays(29);

        LocalDate end = endDate != null ? endDate : LocalDate.now();



        Map<String, Object> result = new HashMap<>();

        SysUser user = userMapper.selectById(userId);

        if (user != null) result.put("userName", user.getNickName() != null ? user.getNickName() : user.getUserName());



        LambdaQueryWrapper<PetServiceOrder> serviceWrapper = new LambdaQueryWrapper<>();

        serviceWrapper.eq(PetServiceOrder::getStaffId, userId);

        serviceWrapper.ge(PetServiceOrder::getCreatedAt, start.atStartOfDay()).le(PetServiceOrder::getCreatedAt, end.atTime(LocalTime.MAX));

        deptStoreScope.applyScope(serviceWrapper, PetServiceOrder::getStoreId);

        List<PetServiceOrder> serviceOrders = serviceOrderMapper.selectList(serviceWrapper);

        result.put("orderCount", serviceOrders.size());

        result.put("salesAmount", serviceOrders.stream().map(PetServiceOrder::getPrice).reduce(BigDecimal.ZERO, BigDecimal::add));



        LambdaQueryWrapper<CommissionRecord> crWrapper = new LambdaQueryWrapper<>();

        crWrapper.eq(CommissionRecord::getUserId, userId);

        crWrapper.ge(CommissionRecord::getCreatedAt, start.atStartOfDay()).le(CommissionRecord::getCreatedAt, end.atTime(LocalTime.MAX));

        deptStoreScope.applyScope(crWrapper, CommissionRecord::getStoreId);

        BigDecimal commission = commissionMapper.selectList(crWrapper).stream()

                .map(CommissionRecord::getCommissionAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        result.put("commission", commission);



        return R.ok(result);

    }

}
