package org.dromara.biz.boarding.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;

import org.dromara.biz.boarding.entity.BoardingOrder;

import org.dromara.biz.boarding.entity.BoardingRecord;

import org.dromara.biz.boarding.mapper.BoardingOrderMapper;

import org.dromara.biz.boarding.mapper.BoardingRecordMapper;

import org.dromara.biz.common.result.PageResult;

import org.dromara.biz.common.result.R;

import org.dromara.biz.common.scope.DeptStoreScope;

import org.dromara.biz.common.utils.DateTimeUtils;

import org.dromara.biz.common.utils.SecurityUtils;

import org.dromara.biz.pet.entity.Pet;

import org.dromara.biz.pet.service.PetService;

import org.dromara.system.domain.SysUser;
import org.dromara.system.mapper.SysUserMapper;


import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.util.StringUtils;

import org.springframework.web.bind.annotation.*;



import java.time.LocalDateTime;

import java.util.*;

import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;



@Tag(name = "寄养记录管理")

@RestController

@RequestMapping("/boarding/record")

@RequiredArgsConstructor

public class BoardingRecordController {



    private final BoardingRecordMapper recordMapper;

    private final BoardingOrderMapper orderMapper;

    private final PetService petService;

    private final SysUserMapper userMapper;

    private final DeptStoreScope deptStoreScope;



    @Operation(summary = "分页查询寄养记录")

    @SaCheckPermission("biz:boarding:record:query")

    @GetMapping("/page")

    public R<PageResult<BoardingRecord>> page(

            PageQuery pageQuery,

            @RequestParam(required = false) Long boardingId,

            @RequestParam(required = false) String keyword,

            @RequestParam(required = false) String dateStart,

            @RequestParam(required = false) String dateEnd) {



        Page<BoardingRecord> page = pageQuery.build();

        LambdaQueryWrapper<BoardingRecord> wrapper = new LambdaQueryWrapper<>();

        if (boardingId != null) wrapper.eq(BoardingRecord::getBoardingId, boardingId);

        if (StringUtils.hasText(keyword)) wrapper.like(BoardingRecord::getContent, keyword);

        if (StringUtils.hasText(dateStart)) wrapper.ge(BoardingRecord::getRecordTime, DateTimeUtils.parseDateTime(dateStart + " 00:00:00"));

        if (StringUtils.hasText(dateEnd)) wrapper.le(BoardingRecord::getRecordTime, DateTimeUtils.parseDateTime(dateEnd + " 23:59:59"));

        deptStoreScope.applyScopeViaParent(wrapper, "boarding_order", "boarding_id");

        wrapper.orderByDesc(BoardingRecord::getRecordTime);



        Page<BoardingRecord> result = recordMapper.selectPage(page, wrapper);

        fillNames(result.getRecords());

        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));

    }



    private void fillNames(List<BoardingRecord> records) {

        if (records == null || records.isEmpty()) return;



        Set<Long> boardingIds = records.stream().map(BoardingRecord::getBoardingId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, BoardingOrder> orderMap = boardingIds.isEmpty() ? Collections.emptyMap() :

                orderMapper.selectBatchIds(boardingIds).stream().collect(Collectors.toMap(BoardingOrder::getId, o -> o, (a, b) -> a));



        Set<Long> petIds = orderMap.values().stream().map(BoardingOrder::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, String> petMap = petIds.isEmpty() ? Collections.emptyMap() :

                petService.listByIds(petIds).stream().collect(Collectors.toMap(Pet::getId, Pet::getName, (a, b) -> a));



        for (BoardingRecord r : records) {

            BoardingOrder order = orderMap.get(r.getBoardingId());

            if (order != null) {

                r.setOrderNo(order.getOrderNo());

                r.setPetName(petMap.get(order.getPetId()));

            }

            r.setFeederName(r.getOperatorName());

        }

    }



    @Operation(summary = "新增寄养记录")

    @SaCheckPermission("biz:boarding:record:add")

    @PostMapping

    public R<Void> save(@RequestBody BoardingRecord record) {

        requireOwnedBoarding(record.getBoardingId());

        if (record.getRecordTime() == null) record.setRecordTime(LocalDateTime.now());

        Long userId = SecurityUtils.getUserId();

        if (record.getOperatorId() == null) record.setOperatorId(userId);

        if (!StringUtils.hasText(record.getOperatorName())) {

            String operatorName = null;

            if (userId != null) {

                SysUser user = userMapper.selectById(userId);

                if (user != null) operatorName = user.getNickName() != null ? user.getNickName() : user.getUserName();

            }

            record.setOperatorName(operatorName != null ? operatorName : "系统");

        }

        recordMapper.insert(record);

        return R.ok();

    }



    @Operation(summary = "更新寄养记录")

    @SaCheckPermission("biz:boarding:record:edit")

    @PutMapping

    public R<Void> update(@RequestBody BoardingRecord record) {

        BoardingRecord exists = recordMapper.selectById(record.getId());

        if (exists == null) throw new org.dromara.biz.common.exception.BusinessException("寄养记录不存在");

        requireOwnedBoarding(exists.getBoardingId());

        recordMapper.updateById(record);

        return R.ok();

    }



    @Operation(summary = "删除寄养记录")

    @SaCheckPermission("biz:boarding:record:remove")

    @DeleteMapping("/{id}")

    public R<Void> delete(@PathVariable Long id) {

        BoardingRecord exists = recordMapper.selectById(id);

        if (exists == null) throw new org.dromara.biz.common.exception.BusinessException("寄养记录不存在");

        requireOwnedBoarding(exists.getBoardingId());

        recordMapper.deleteById(id);

        return R.ok();

    }



    private void requireOwnedBoarding(Long boardingId) {

        if (boardingId == null) return;

        BoardingOrder order = orderMapper.selectById(boardingId);

        if (order == null) throw new org.dromara.biz.common.exception.BusinessException("寄养单不存在");

        deptStoreScope.requireOwned(order.getStoreId(), "该寄养单");

    }

}
