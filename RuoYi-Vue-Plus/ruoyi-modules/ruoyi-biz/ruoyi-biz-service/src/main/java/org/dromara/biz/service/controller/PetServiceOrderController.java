package org.dromara.biz.service.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.appointment.entity.Appointment;
import org.dromara.biz.appointment.service.AppointmentService;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.service.entity.PetServiceOrder;
import org.dromara.biz.service.mapper.PetServiceOrderMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "美容洗浴服务订单")
@RestController
@RequestMapping("/service/order")
@RequiredArgsConstructor
public class PetServiceOrderController {

    private final PetServiceOrderMapper mapper;
    private final DeptStoreScope deptStoreScope;
    private final AppointmentService appointmentService;

    @Operation(summary = "分页查询服务订单")
    @SaCheckPermission("biz:service:order:query")
    @GetMapping("/page")
    public R<PageResult<PetServiceOrder>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long memberId,
            @RequestParam(required = false) Long staffId) {

        Page<PetServiceOrder> page = pageQuery.build();
        LambdaQueryWrapper<PetServiceOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.like(PetServiceOrder::getOrderNo, keyword);
        if (status != null) wrapper.eq(PetServiceOrder::getStatus, status);
        if (memberId != null) wrapper.eq(PetServiceOrder::getMemberId, memberId);
        if (staffId != null) wrapper.eq(PetServiceOrder::getStaffId, staffId);
        deptStoreScope.applyScope(wrapper, PetServiceOrder::getStoreId);
        wrapper.orderByDesc(PetServiceOrder::getCreatedAt);

        Page<PetServiceOrder> result = mapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "详情")
    @SaCheckPermission("biz:service:order:query")
    @GetMapping("/{id}")
    public R<PetServiceOrder> getById(@PathVariable Long id) {
        PetServiceOrder order = mapper.selectById(id);
        if (order != null) deptStoreScope.requireCovered(order.getStoreId(), "该服务订单");
        return R.ok(order);
    }

    @Operation(summary = "新增")
    @SaCheckPermission("biz:service:order:add")
    @PostMapping
    @Transactional(rollbackFor = Exception.class)
    public R<String> save(@RequestBody PetServiceOrder order) {
        if (!StringUtils.hasText(order.getOrderNo())) {
            order.setOrderNo("FW" + System.currentTimeMillis());
        }
        if (order.getStatus() == null) order.setStatus(0);
        order.setStoreId(deptStoreScope.resolveStoreId(order.getStoreId()));
        mapper.insert(order);

        if (order.getAppointmentId() != null) {
            Appointment appointment = appointmentService.getById(order.getAppointmentId());
            if (appointment != null) {
                deptStoreScope.requireOwned(appointment.getStoreId(), "该预约");
                appointment.setStatus(4);
                appointment.setServiceOrderId(order.getId());
                appointmentService.updateById(appointment);
            }
        }
        return R.ok(order.getOrderNo());
    }

    @Operation(summary = "更新")
    @SaCheckPermission("biz:service:order:edit")
    @PutMapping
    public R<Void> update(@RequestBody PetServiceOrder order) {
        PetServiceOrder exists = mapper.selectById(order.getId());
        if (exists == null) throw new BusinessException("订单不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该服务订单");
        if (exists.getStatus() != null && exists.getStatus() == 2) {
            throw new BusinessException("已完成的服务订单不可修改");
        }
        if (order.getStoreId() != null) deptStoreScope.requireOwned(order.getStoreId(), "目标店铺");
        mapper.updateById(order);
        return R.ok();
    }

    @Operation(summary = "开始服务")
    @SaCheckPermission("biz:service:order:start")
    @PostMapping("/{id}/start")
    public R<Void> start(@PathVariable Long id) {
        PetServiceOrder o = mapper.selectById(id);
        if (o == null) throw new BusinessException("订单不存在");
        deptStoreScope.requireOwned(o.getStoreId(), "该服务订单");
        o.setStatus(1);
        o.setStartTime(LocalDateTime.now());
        mapper.updateById(o);
        return R.ok();
    }

    @Operation(summary = "完成服务")
    @SaCheckPermission("biz:service:order:finish")
    @PostMapping("/{id}/finish")
    public R<Void> finish(@PathVariable Long id) {
        PetServiceOrder o = mapper.selectById(id);
        if (o == null) throw new BusinessException("订单不存在");
        deptStoreScope.requireOwned(o.getStoreId(), "该服务订单");
        o.setStatus(2);
        o.setEndTime(LocalDateTime.now());
        o.setCompleteTime(LocalDateTime.now());
        mapper.updateById(o);
        if (o.getAppointmentId() != null) {
            Appointment appointment = appointmentService.getById(o.getAppointmentId());
            if (appointment != null) {
                appointment.setStatus(2);
                appointmentService.updateById(appointment);
            }
        }
        return R.ok();
    }

    @Operation(summary = "取消订单")
    @SaCheckPermission("biz:service:order:cancel")
    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id) {
        PetServiceOrder o = mapper.selectById(id);
        if (o == null) throw new BusinessException("订单不存在");
        deptStoreScope.requireOwned(o.getStoreId(), "该服务订单");
        o.setStatus(3);
        mapper.updateById(o);
        if (o.getAppointmentId() != null) {
            Appointment appointment = appointmentService.getById(o.getAppointmentId());
            if (appointment != null) {
                appointment.setStatus(1);
                appointment.setServiceOrderId(null);
                appointmentService.updateById(appointment);
            }
        }
        return R.ok();
    }

    @Operation(summary = "删除")
    @SaCheckPermission("biz:service:order:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        PetServiceOrder exists = mapper.selectById(id);
        if (exists == null) throw new BusinessException("订单不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该服务订单");
        if (exists.getStatus() != null && exists.getStatus() == 2) {
            throw new BusinessException("已完成的服务订单不可删除");
        }
        mapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "待服务订单(今日)")
    @SaCheckPermission("biz:service:order:query")
    @GetMapping("/pending-today")
    public R<java.util.List<PetServiceOrder>> pendingToday() {
        LocalDateTime start = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime end = LocalDateTime.now().toLocalDate().atTime(23, 59, 59);
        LambdaQueryWrapper<PetServiceOrder> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(PetServiceOrder::getStatus, 0, 1);
        wrapper.ge(PetServiceOrder::getAppointmentTime, start);
        wrapper.le(PetServiceOrder::getAppointmentTime, end);
        deptStoreScope.applyScope(wrapper, PetServiceOrder::getStoreId);
        wrapper.orderByAsc(PetServiceOrder::getAppointmentTime);
        return R.ok(mapper.selectList(wrapper));
    }
}
