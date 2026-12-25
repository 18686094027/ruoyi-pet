package org.dromara.biz.appointment.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.utils.CodeGenerator;
import org.dromara.biz.appointment.entity.Appointment;
import org.dromara.biz.appointment.service.AppointmentService;
import org.dromara.biz.appointment.vo.AppointmentVO;
import org.dromara.biz.member.entity.Member;
import org.dromara.biz.member.service.MemberService;
import org.dromara.biz.pet.entity.Pet;
import org.dromara.biz.pet.service.PetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "预约管理")
@RestController
@RequestMapping("/appointment")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final MemberService memberService;
    private final PetService petService;
    private final DeptStoreScope deptStoreScope;

    private static final Map<Integer, String> SERVICE_TYPE_MAP = new HashMap<>();
    private static final Map<String, Integer> SERVICE_NAME_TO_TYPE_MAP = new HashMap<>();
    static {
        SERVICE_TYPE_MAP.put(1, "美容洗澡");
        SERVICE_TYPE_MAP.put(2, "美容造型");
        SERVICE_TYPE_MAP.put(3, "SPA护理");
        SERVICE_TYPE_MAP.put(4, "基础护理");
        SERVICE_TYPE_MAP.put(5, "寄养服务");
        SERVICE_TYPE_MAP.put(6, "训练服务");
        SERVICE_TYPE_MAP.put(99, "其他");

        SERVICE_NAME_TO_TYPE_MAP.put("美容洗澡", 1);
        SERVICE_NAME_TO_TYPE_MAP.put("美容造型", 2);
        SERVICE_NAME_TO_TYPE_MAP.put("spa护理", 3);
        SERVICE_NAME_TO_TYPE_MAP.put("spa", 3);
        SERVICE_NAME_TO_TYPE_MAP.put("基础护理", 4);
        SERVICE_NAME_TO_TYPE_MAP.put("寄养服务", 5);
        SERVICE_NAME_TO_TYPE_MAP.put("训练服务", 6);
    }

    @Operation(summary = "分页查询预约")
    @SaCheckPermission("biz:appointment:query")
    @GetMapping("/page")
    public R<PageResult<AppointmentVO>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String date) {

        Page<Appointment> page = pageQuery.build();
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Appointment::getAppointmentNo, keyword);
        }
        if (status != null) wrapper.eq(Appointment::getStatus, status);
        if (StringUtils.hasText(date)) {
            LocalDate d = LocalDate.parse(date);
            LocalDateTime start = d.atStartOfDay();
            LocalDateTime end = d.plusDays(1).atStartOfDay();
            wrapper.ge(Appointment::getAppointmentDate, start).lt(Appointment::getAppointmentDate, end);
        }
        deptStoreScope.applyScope(wrapper, Appointment::getStoreId);
        wrapper.orderByAsc(Appointment::getStatus).orderByDesc(Appointment::getUpdatedAt);

        Page<Appointment> result = appointmentService.page(page, wrapper);
        List<AppointmentVO> voList = buildVOList(result.getRecords());
        PageResult<AppointmentVO> pr = PageResult.of(voList, result.getTotal(), result.getCurrent(), result.getSize());
        return R.ok(pr);
    }

    private List<AppointmentVO> buildVOList(List<Appointment> list) {
        if (list == null || list.isEmpty()) return List.of();

        Set<Long> memberIds = list.stream().map(Appointment::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> petIds = list.stream().map(Appointment::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, Member> memberMap = memberIds.isEmpty() ? new HashMap<>() :
            memberService.listByIds(memberIds).stream().collect(Collectors.toMap(Member::getId, m -> m, (a, b) -> a));
        Map<Long, Pet> petMap = petIds.isEmpty() ? new HashMap<>() :
            petService.listByIds(petIds).stream().collect(Collectors.toMap(Pet::getId, p -> p, (a, b) -> a));

        return list.stream().map(a -> {
            AppointmentVO vo = new AppointmentVO();
            BeanUtils.copyProperties(a, vo);
            if (a.getAppointmentDate() != null) {
                vo.setAppointmentDate(a.getAppointmentDate().toLocalDate());
            }

            if (a.getMemberId() != null) {
                Member m = memberMap.get(a.getMemberId());
                if (m != null) {
                    vo.setMemberName(m.getNickname() != null ? m.getNickname() : m.getRealName());
                    if (!StringUtils.hasText(vo.getMemberPhone())) {
                        vo.setMemberPhone(m.getPhone());
                    }
                }
            }

            if (a.getPetId() != null) {
                Pet p = petMap.get(a.getPetId());
                if (p != null) {
                    if (!StringUtils.hasText(vo.getPetName())) {
                        vo.setPetName(p.getName());
                    }
                    vo.setPetBreed(p.getBreed());
                }
            }

            if (!StringUtils.hasText(vo.getMemberPhone()) && StringUtils.hasText(a.getMemberPhone())) {
                vo.setMemberPhone(a.getMemberPhone());
            }
            if (!StringUtils.hasText(vo.getPetName()) && StringUtils.hasText(a.getPetName())) {
                vo.setPetName(a.getPetName());
            }

            vo.setServiceName(SERVICE_TYPE_MAP.getOrDefault(a.getServiceType(), "其他"));

            if (a.getAppointmentDate() != null) {
                vo.setStartTime(a.getAppointmentDate());
            } else if (a.getAppointmentTime() != null) {
                vo.setStartTime(a.getAppointmentTime());
            }
            if (vo.getStartTime() != null && a.getDuration() != null) {
                vo.setEndTime(vo.getStartTime().plusMinutes(a.getDuration()));
            }
            vo.setPrice(a.getTotalAmount());

            return vo;
        }).collect(Collectors.toList());
    }

    @Operation(summary = "当日预约统计")
    @SaCheckPermission("biz:appointment:query")
    @GetMapping("/stats/today")
    public R<Map<String, Long>> todayStats() {
        LocalDate today = LocalDate.now();
        LocalDateTime start = today.atStartOfDay();
        LocalDateTime end = today.plusDays(1).atStartOfDay();
        LambdaQueryWrapper<Appointment> baseWrapper = new LambdaQueryWrapper<Appointment>()
                .ge(Appointment::getAppointmentDate, start).lt(Appointment::getAppointmentDate, end);
        deptStoreScope.applyScope(baseWrapper, Appointment::getStoreId);
        long total = appointmentService.count(baseWrapper);
        LambdaQueryWrapper<Appointment> completedWrapper = new LambdaQueryWrapper<Appointment>()
                .ge(Appointment::getAppointmentDate, start).lt(Appointment::getAppointmentDate, end).eq(Appointment::getStatus, 2);
        deptStoreScope.applyScope(completedWrapper, Appointment::getStoreId);
        long completed = appointmentService.count(completedWrapper);
        LambdaQueryWrapper<Appointment> pendingWrapper = new LambdaQueryWrapper<Appointment>()
                .ge(Appointment::getAppointmentDate, start).lt(Appointment::getAppointmentDate, end).in(Appointment::getStatus, 1, 4);
        deptStoreScope.applyScope(pendingWrapper, Appointment::getStoreId);
        long pending = appointmentService.count(pendingWrapper);
        LambdaQueryWrapper<Appointment> cancelledWrapper = new LambdaQueryWrapper<Appointment>()
                .ge(Appointment::getAppointmentDate, start).lt(Appointment::getAppointmentDate, end).eq(Appointment::getStatus, 3);
        deptStoreScope.applyScope(cancelledWrapper, Appointment::getStoreId);
        long cancelled = appointmentService.count(cancelledWrapper);
        Map<String, Long> stats = new HashMap<>();
        stats.put("total", total);
        stats.put("completed", completed);
        stats.put("pending", pending);
        stats.put("cancelled", cancelled);
        return R.ok(stats);
    }

    @Operation(summary = "预约详情")
    @SaCheckPermission("biz:appointment:query")
    @GetMapping("/{id}")
    public R<AppointmentVO> getById(@PathVariable Long id) {
        Appointment a = appointmentService.getById(id);
        if (a == null) return R.ok(null);
        deptStoreScope.requireCovered(a.getStoreId(), "该预约");
        return R.ok(buildVOList(List.of(a)).get(0));
    }

    @Operation(summary = "列表查询（下拉选择）")
    @SaCheckPermission("biz:appointment:query")
    @GetMapping("/list")
    public R<List<AppointmentVO>> list() {
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<Appointment>()
                .orderByDesc(Appointment::getCreatedAt).last("limit 200");
        deptStoreScope.applyScope(wrapper, Appointment::getStoreId);
        List<Appointment> list = appointmentService.list(wrapper);
        return R.ok(buildVOList(list));
    }

    @Operation(summary = "待服务预约（服务订单选择）")
    @SaCheckPermission("biz:appointment:query")
    @GetMapping("/pending-options")
    public R<List<Map<String, Object>>> pendingOptions() {
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getStatus, 1)
                .orderByAsc(Appointment::getAppointmentDate)
                .last("limit 500");
        deptStoreScope.applyScope(wrapper, Appointment::getStoreId);
        List<Appointment> list = appointmentService.list(wrapper);
        List<AppointmentVO> voList = buildVOList(list);
        List<Map<String, Object>> options = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Appointment a = list.get(i);
            AppointmentVO vo = voList.get(i);
            Map<String, Object> opt = new LinkedHashMap<>();
            opt.put("value", a.getId());
            StringBuilder label = new StringBuilder();
            if (StringUtils.hasText(a.getAppointmentNo())) label.append(a.getAppointmentNo());
            if (StringUtils.hasText(vo.getMemberName())) label.append(" ").append(vo.getMemberName());
            if (StringUtils.hasText(vo.getPetName())) label.append(" ").append(vo.getPetName());
            if (a.getAppointmentDate() != null) label.append(" ").append(a.getAppointmentDate().toLocalDate());
            opt.put("label", label.toString().trim());
            opt.put("id", a.getId());
            opt.put("appointmentNo", a.getAppointmentNo());
            opt.put("memberId", a.getMemberId());
            opt.put("memberName", vo.getMemberName());
            opt.put("memberPhone", vo.getMemberPhone());
            opt.put("petId", a.getPetId());
            opt.put("petName", vo.getPetName());
            opt.put("serviceItemId", a.getServiceItemId());
            opt.put("serviceItemName", a.getServiceItemName());
            opt.put("appointmentDate", a.getAppointmentDate());
            opt.put("employeeId", a.getEmployeeId());
            opt.put("employeeName", a.getEmployeeName());
            options.add(opt);
        }
        return R.ok(options);
    }

    @Operation(summary = "按店铺查询待服务预约（服务订单回填）")
    @SaCheckPermission("biz:appointment:query")
    @GetMapping("/list-for-order")
    public R<List<Map<String, Object>>> listForOrder() {
        LambdaQueryWrapper<Appointment> wrapper = new LambdaQueryWrapper<Appointment>()
                .eq(Appointment::getStatus, 1)
                .orderByAsc(Appointment::getAppointmentDate);
        deptStoreScope.applyScope(wrapper, Appointment::getStoreId);
        List<Appointment> list = appointmentService.list(wrapper);
        List<AppointmentVO> voList = buildVOList(list);
        List<Map<String, Object>> options = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Appointment a = list.get(i);
            AppointmentVO vo = voList.get(i);
            Map<String, Object> opt = new LinkedHashMap<>();
            opt.put("id", a.getId());
            opt.put("appointmentNo", a.getAppointmentNo());
            opt.put("memberId", a.getMemberId());
            opt.put("memberName", vo.getMemberName());
            opt.put("memberPhone", vo.getMemberPhone());
            opt.put("petId", a.getPetId());
            opt.put("petName", vo.getPetName());
            opt.put("serviceItemId", a.getServiceItemId());
            opt.put("serviceItemName", a.getServiceItemName());
            opt.put("employeeId", a.getEmployeeId());
            opt.put("employeeName", a.getEmployeeName());
            opt.put("appointmentDate", a.getAppointmentDate());
            opt.put("appointmentTime", a.getAppointmentTime());
            StringBuilder label = new StringBuilder();
            if (StringUtils.hasText(a.getAppointmentNo())) label.append(a.getAppointmentNo());
            if (StringUtils.hasText(vo.getMemberName())) label.append(" ").append(vo.getMemberName());
            else if (StringUtils.hasText(vo.getMemberPhone())) label.append(" ").append(vo.getMemberPhone());
            if (StringUtils.hasText(vo.getPetName())) label.append(" ").append(vo.getPetName());
            if (a.getAppointmentDate() != null) label.append(" ").append(a.getAppointmentDate().toLocalDate());
            opt.put("label", label.toString().trim());
            options.add(opt);
        }
        return R.ok(options);
    }

    private Appointment voToEntity(AppointmentVO vo) {
        Appointment e = new Appointment();
        BeanUtils.copyProperties(vo, e);

        if (e.getMemberId() == null && StringUtils.hasText(vo.getMemberPhone())) {
            e.setMemberPhone(vo.getMemberPhone());
            Member m = memberService.getOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getPhone, vo.getMemberPhone()).last("limit 1"));
            if (m != null) {
                e.setMemberId(m.getId());
            }
        }
        if (e.getMemberId() == null && StringUtils.hasText(vo.getMemberName())) {
            Member m = memberService.getOne(new LambdaQueryWrapper<Member>()
                .eq(Member::getNickname, vo.getMemberName())
                .or().eq(Member::getRealName, vo.getMemberName()).last("limit 1"));
            if (m != null) {
                e.setMemberId(m.getId());
                if (!StringUtils.hasText(e.getMemberPhone()) && StringUtils.hasText(m.getPhone())) {
                    e.setMemberPhone(m.getPhone());
                }
            }
        }

        if (StringUtils.hasText(vo.getPetName())) {
            e.setPetName(vo.getPetName());
            LambdaQueryWrapper<Pet> petW = new LambdaQueryWrapper<Pet>().eq(Pet::getName, vo.getPetName());
            if (e.getMemberId() != null) {
                petW.eq(Pet::getMemberId, e.getMemberId());
            }
            petW.last("limit 1");
            Pet pet = petService.getOne(petW);
            if (pet != null) {
                e.setPetId(pet.getId());
                if (e.getMemberId() == null) {
                    e.setMemberId(pet.getMemberId());
                }
                if (!StringUtils.hasText(e.getMemberPhone()) && e.getMemberId() != null) {
                    Member m = memberService.getById(e.getMemberId());
                    if (m != null && StringUtils.hasText(m.getPhone())) {
                        e.setMemberPhone(m.getPhone());
                    }
                }
            }
        }

        if (vo.getStartTime() != null) {
            e.setAppointmentDate(vo.getStartTime());
            e.setAppointmentTime(vo.getStartTime());
        }
        if (vo.getEndTime() != null) {
            e.setEndDate(vo.getEndTime());
        }
        if (e.getTotalAmount() == null && vo.getPrice() != null) {
            e.setTotalAmount(vo.getPrice());
        }
        if (e.getServiceType() == null && StringUtils.hasText(vo.getServiceName())) {
            Integer type = SERVICE_NAME_TO_TYPE_MAP.get(vo.getServiceName().toLowerCase(Locale.ROOT));
            if (type == null) {
                type = SERVICE_NAME_TO_TYPE_MAP.get(vo.getServiceName());
            }
            e.setServiceType(type != null ? type : 99);
        }
        return e;
    }

    @Operation(summary = "新增预约")
    @SaCheckPermission("biz:appointment:add")
    @PostMapping
    public R<Void> save(@RequestBody AppointmentVO vo) {
        Appointment entity = voToEntity(vo);

        if (!StringUtils.hasText(entity.getAppointmentNo())) {
            String no = "AP" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
            entity.setAppointmentNo(no);
        }
        if (entity.getPayStatus() == null) {
            entity.setPayStatus(0);
        }
        if (entity.getPaidAmount() == null) {
            entity.setPaidAmount(BigDecimal.ZERO);
        }
        entity.setStoreId(deptStoreScope.resolveStoreId(entity.getStoreId()));

        appointmentService.save(entity);
        return R.ok();
    }

    @Operation(summary = "更新预约")
    @SaCheckPermission("biz:appointment:edit")
    @PutMapping
    public R<Void> update(@RequestBody AppointmentVO vo) {
        Appointment entity = voToEntity(vo);
        Appointment exists = appointmentService.getById(entity.getId());
        if (exists == null) throw new org.dromara.biz.common.exception.BusinessException("预约不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该预约");
        if (exists.getStatus() != null && exists.getStatus() == 2) {
            throw new org.dromara.biz.common.exception.BusinessException("已完成的预约不可修改");
        }
        if (entity.getStoreId() != null) deptStoreScope.requireOwned(entity.getStoreId(), "目标店铺");
        appointmentService.updateById(entity);
        return R.ok();
    }

    @Operation(summary = "删除预约")
    @SaCheckPermission("biz:appointment:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        Appointment exists = appointmentService.getById(id);
        if (exists == null) throw new org.dromara.biz.common.exception.BusinessException("预约不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该预约");
        if (exists.getStatus() != null && exists.getStatus() == 2) {
            throw new org.dromara.biz.common.exception.BusinessException("已完成的预约不可删除");
        }
        appointmentService.removeById(id);
        return R.ok();
    }
}
