package org.dromara.biz.service.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.service.dto.BatchScheduleParam;
import org.dromara.biz.service.entity.StaffSchedule;
import org.dromara.biz.service.mapper.StaffScheduleMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "员工排班管理")
@RestController
@RequestMapping("/service/schedule")
@RequiredArgsConstructor
public class StaffScheduleController {

    private final StaffScheduleMapper mapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "分页查询排班")
    @SaCheckPermission("biz:service:schedule:query")
    @GetMapping("/page")
    public R<PageResult<Map<String, Object>>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String workDate,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) {

        Page<StaffSchedule> page = pageQuery.build();
        LambdaQueryWrapper<StaffSchedule> wrapper = new LambdaQueryWrapper<>();
        if (userId != null) wrapper.eq(StaffSchedule::getUserId, userId);
        String eqDate = StringUtils.hasText(date) ? date : workDate;
        if (StringUtils.hasText(eqDate)) wrapper.eq(StaffSchedule::getScheduleDate, eqDate);
        if (StringUtils.hasText(startDate)) wrapper.ge(StaffSchedule::getScheduleDate, startDate);
        if (StringUtils.hasText(endDate)) wrapper.le(StaffSchedule::getScheduleDate, endDate);
        deptStoreScope.applyScope(wrapper, StaffSchedule::getStoreId);
        wrapper.orderByAsc(StaffSchedule::getScheduleDate).orderByAsc(StaffSchedule::getStartTime);

        Page<StaffSchedule> result = mapper.selectPage(page, wrapper);
        List<Map<String, Object>> records = new ArrayList<>();
        for (StaffSchedule s : result.getRecords()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("workDate", s.getScheduleDate());
            m.put("scheduleDate", s.getScheduleDate());
            m.put("staffId", s.getUserId());
            m.put("staffName", s.getUserName());
            m.put("userName", s.getUserName());
            m.put("shiftType", s.getShiftType());
            m.put("startTime", s.getStartTime());
            m.put("endTime", s.getEndTime());
            m.put("status", s.getStatus());
            m.put("remark", s.getRemark());
            records.add(m);
        }
        return R.ok(PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "按日期分组的排班日历")
    @SaCheckPermission("biz:service:schedule:query")
    @GetMapping("/calendar")
    public R<List<Map<String, Object>>> calendar(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) Long userId) {

        if (!StringUtils.hasText(startDate) || !StringUtils.hasText(endDate)) {
            java.time.LocalDate base = StringUtils.hasText(date) ? java.time.LocalDate.parse(date) : java.time.LocalDate.now();
            int dow = base.getDayOfWeek().getValue();
            startDate = base.minusDays(dow - 1).toString();
            endDate = base.plusDays(7 - dow).toString();
        }

        LambdaQueryWrapper<StaffSchedule> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(StaffSchedule::getScheduleDate, startDate);
        wrapper.le(StaffSchedule::getScheduleDate, endDate);
        if (userId != null) wrapper.eq(StaffSchedule::getUserId, userId);
        deptStoreScope.applyScope(wrapper, StaffSchedule::getStoreId);
        wrapper.orderByAsc(StaffSchedule::getScheduleDate).orderByAsc(StaffSchedule::getStartTime);

        List<StaffSchedule> list = mapper.selectList(wrapper);
        List<Map<String, Object>> result = new ArrayList<>();
        for (StaffSchedule s : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", s.getId());
            m.put("workDate", s.getScheduleDate());
            m.put("scheduleDate", s.getScheduleDate());
            m.put("staffId", s.getUserId());
            m.put("staffName", s.getUserName());
            m.put("userName", s.getUserName());
            m.put("shiftType", s.getShiftType());
            m.put("startTime", s.getStartTime());
            m.put("endTime", s.getEndTime());
            m.put("status", s.getStatus());
            m.put("remark", s.getRemark());
            result.add(m);
        }
        return R.ok(result);
    }
    @Operation(summary = "新增排班")
    @SaCheckPermission("biz:service:schedule:add")
    @PostMapping
    public R<Void> save(@RequestBody StaffSchedule schedule) {
        schedule.setStoreId(deptStoreScope.resolveStoreId(schedule.getStoreId()));
        mapper.insert(schedule);
        return R.ok();
    }

    @Operation(summary = "批量设置排班")
    @SaCheckPermission("biz:service:schedule:batch")
    @PostMapping("/batch")
    public R<Void> batchSave(@RequestBody BatchScheduleParam param) {
        if (param.getStaffIds() == null || param.getStaffIds().isEmpty()) {
            return R.ok();
        }
        Long storeId = deptStoreScope.resolveStoreId(null);
        Map<Long, String> nameMap = param.getUserNames() != null ? param.getUserNames() : Collections.emptyMap();
        java.time.LocalDate start = java.time.LocalDate.parse(param.getStartDate());
        java.time.LocalDate end = java.time.LocalDate.parse(param.getEndDate());
        for (java.time.LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            for (Long userId : param.getStaffIds()) {
                StaffSchedule s = new StaffSchedule();
                s.setStoreId(storeId);
                s.setUserId(userId);
                s.setUserName(nameMap.get(userId));
                s.setScheduleDate(d.toString());
                s.setShiftType(param.getShiftType());
                s.setStartTime(param.getStartTime() != null ? formatTime(param.getStartTime()) : defaultStartTime(param.getShiftType()));
                s.setEndTime(param.getEndTime() != null ? formatTime(param.getEndTime()) : defaultEndTime(param.getShiftType()));
                s.setStatus(param.getStatus() != null ? param.getStatus() : 1);
                s.setDeleted(0);
                s.setRemark(param.getRemark());
                mapper.insert(s);
            }
        }
        return R.ok();
    }

    private String formatTime(Integer minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        return String.format("%02d:%02d:00", h, m);
    }

    private String defaultStartTime(Integer shiftType) {
        if (shiftType == null) return "09:00:00";
        return switch (shiftType) {
            case 1 -> "09:00:00";
            case 2 -> "13:00:00";
            case 3 -> "17:00:00";
            case 4 -> "00:00:00";
            default -> "09:00:00";
        };
    }

    private String defaultEndTime(Integer shiftType) {
        if (shiftType == null) return "12:00:00";
        return switch (shiftType) {
            case 1 -> "12:00:00";
            case 2 -> "17:00:00";
            case 3 -> "21:00:00";
            case 4 -> "00:00:00";
            default -> "12:00:00";
        };
    }

    @Operation(summary = "更新排班")
    @SaCheckPermission("biz:service:schedule:edit")
    @PutMapping
    public R<Void> update(@RequestBody StaffSchedule schedule) {
        StaffSchedule exists = mapper.selectById(schedule.getId());
        if (exists == null) throw new BusinessException("排班不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该排班");
        if (schedule.getStoreId() != null) deptStoreScope.requireOwned(schedule.getStoreId(), "目标店铺");
        mapper.updateById(schedule);
        return R.ok();
    }

    @Operation(summary = "删除排班")
    @SaCheckPermission("biz:service:schedule:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        StaffSchedule exists = mapper.selectById(id);
        if (exists == null) throw new BusinessException("排班不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该排班");
        mapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "按日期删除排班")
    @SaCheckPermission("biz:service:schedule:remove")
    @DeleteMapping("/by-date")
    public R<Void> deleteByDate(@RequestParam String date, @RequestParam(required = false) Long userId) {
        LambdaQueryWrapper<StaffSchedule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StaffSchedule::getScheduleDate, date);
        if (userId != null) wrapper.eq(StaffSchedule::getUserId, userId);
        deptStoreScope.applyScope(wrapper, StaffSchedule::getStoreId);
        mapper.delete(wrapper);
        return R.ok();
    }

    @Operation(summary = "技师列表(按角色)")
    @SaCheckPermission("biz:service:schedule:query")
    @GetMapping("/staff-list")
    public R<List<Map<String, Object>>> staffList(
            @RequestParam(required = false, defaultValue = "staff") String roleKey) {
        List<Map<String, Object>> list = mapper.selectStaffByRole(roleKey);
        return R.ok(list);
    }

    @Operation(summary = "今日在岗技师列表")
    @SaCheckPermission("biz:service:schedule:query")
    @GetMapping("/today-staff")
    public R<List<StaffSchedule>> todayStaff() {
        String today = java.time.LocalDate.now().toString();
        LambdaQueryWrapper<StaffSchedule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StaffSchedule::getScheduleDate, today);
        wrapper.eq(StaffSchedule::getStatus, 1);
        deptStoreScope.applyScope(wrapper, StaffSchedule::getStoreId);
        wrapper.orderByAsc(StaffSchedule::getStartTime);
        return R.ok(mapper.selectList(wrapper));
    }
}
