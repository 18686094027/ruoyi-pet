package org.dromara.biz.boarding.controller;



import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;

import org.dromara.biz.boarding.entity.BoardingOrder;

import org.dromara.biz.boarding.entity.BoardingRecord;

import org.dromara.biz.boarding.entity.BoardingRoom;

import org.dromara.biz.boarding.entity.BoardingTrack;

import org.dromara.biz.boarding.mapper.BoardingRecordMapper;

import org.dromara.biz.boarding.mapper.BoardingRoomMapper;

import org.dromara.biz.boarding.mapper.BoardingTrackMapper;

import org.dromara.biz.boarding.service.BoardingService;

import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.result.PageResult;

import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.utils.CodeGenerator;

import org.dromara.biz.common.utils.DateTimeUtils;

import org.dromara.biz.member.entity.Member;

import org.dromara.biz.member.service.MemberService;

import org.dromara.biz.pet.entity.Pet;

import org.dromara.biz.pet.service.PetService;

import io.swagger.v3.oas.annotations.Operation;

import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

import org.springframework.transaction.annotation.Transactional;

import org.springframework.util.StringUtils;

import org.springframework.web.bind.annotation.*;



import java.math.BigDecimal;

import java.time.LocalDateTime;

import java.util.*;

import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;



@Tag(name = "寄养管理")

@RestController

@RequestMapping("/boarding/order")

@RequiredArgsConstructor

public class BoardingController {



    private final BoardingService boardingService;

    private final BoardingRecordMapper recordMapper;

    private final BoardingRoomMapper roomMapper;

    private final BoardingTrackMapper trackMapper;

    private final MemberService memberService;

    private final PetService petService;

    private final DeptStoreScope deptStoreScope;



    @Operation(summary = "分页查询寄养单")

    @SaCheckPermission("biz:boarding:order:query")

    @GetMapping("/page")

    public R<PageResult<BoardingOrder>> page(

            PageQuery pageQuery,

            @RequestParam(required = false) String keyword,

            @RequestParam(required = false) Integer orderStatus,

            @RequestParam(required = false) Long memberId,

            @RequestParam(required = false) Long storeId,

            @RequestParam(required = false) String dateStart,



            @RequestParam(required = false) String dateEnd) {



        LambdaQueryWrapper<BoardingOrder> wrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(keyword)) wrapper.like(BoardingOrder::getOrderNo, keyword);

        if (orderStatus != null) wrapper.eq(BoardingOrder::getOrderStatus, orderStatus);

        if (memberId != null) wrapper.eq(BoardingOrder::getMemberId, memberId);

        if (storeId != null) wrapper.eq(BoardingOrder::getStoreId, storeId);

        if (StringUtils.hasText(dateStart)) wrapper.ge(BoardingOrder::getCreatedAt, DateTimeUtils.parseDateTime(dateStart + " 00:00:00"));

        if (StringUtils.hasText(dateEnd)) wrapper.le(BoardingOrder::getCreatedAt, DateTimeUtils.parseDateTime(dateEnd + " 23:59:59"));

        deptStoreScope.applyScope(wrapper, BoardingOrder::getStoreId);

        wrapper.orderByDesc(BoardingOrder::getCreatedAt);



        Page<BoardingOrder> result = boardingService.page(pageQuery.build(), wrapper);

        fillNames(result.getRecords());

        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));

    }



    @Operation(summary = "寄养单详情")

    @SaCheckPermission("biz:boarding:order:query")

    @GetMapping("/{id}")

    public R<BoardingOrder> getById(@PathVariable Long id) {

        BoardingOrder order = boardingService.getById(id);

        if (order != null) {

            deptStoreScope.requireCovered(order.getStoreId(), "该寄养单");

            fillNames(Collections.singletonList(order));

        }

        return R.ok(order);

    }



    @Operation(summary = "新增寄养单")

    @SaCheckPermission("biz:boarding:order:add")

    @PostMapping

    @Transactional(rollbackFor = Exception.class)

    public R<String> save(@RequestBody BoardingOrder order) {

        if (!StringUtils.hasText(order.getOrderNo())) {
            order.setOrderNo(CodeGenerator.boardingNo());
        }
        order.setStoreId(deptStoreScope.resolveStoreId(order.getStoreId()));
        if (order.getOrderStatus() == null) order.setOrderStatus(0);
        if (order.getPayStatus() == null) order.setPayStatus(0);
        fillAmountFields(order);
        ensureAmountFieldsNotNull(order);
        boardingService.save(order);

        return R.ok(order.getOrderNo());

    }



    @Operation(summary = "更新寄养单")

    @SaCheckPermission("biz:boarding:order:edit")

    @PutMapping

    public R<Void> update(@RequestBody BoardingOrder order) {

        BoardingOrder exists = boardingService.getById(order.getId());

        if (exists == null) throw new BusinessException("寄养单不存在");

        deptStoreScope.requireOwned(exists.getStoreId(), "该寄养单");

        if (order.getStoreId() != null) deptStoreScope.requireOwned(order.getStoreId(), "目标店铺");

        fillAmountFields(order);

        boardingService.updateById(order);

        return R.ok();

    }



    private void requireOwnedOrder(Long id) {

        BoardingOrder order = boardingService.getById(id);

        if (order == null) throw new org.dromara.biz.common.exception.BusinessException("寄养单不存在");

        deptStoreScope.requireOwned(order.getStoreId(), "该寄养单");

    }



    private void ensureAmountFieldsNotNull(BoardingOrder order) {

        if (order.getTotalAmount() == null) order.setTotalAmount(BigDecimal.ZERO);

        if (order.getUnitPrice() == null) order.setUnitPrice(BigDecimal.ZERO);

        if (order.getDepositAmount() == null) order.setDepositAmount(BigDecimal.ZERO);

        if (order.getPaidAmount() == null) order.setPaidAmount(BigDecimal.ZERO);

    }



    private void fillAmountFields(BoardingOrder order) {

        if (order.getRoomId() == null || order.getStartTime() == null || order.getEndTime() == null) return;

        BoardingRoom room = roomMapper.selectById(order.getRoomId());

        if (room == null) return;

        BigDecimal fee = boardingService.calculateFee(order.getStartTime(), order.getEndTime(), room, order.getBoardType());

        boolean totalMissing = order.getTotalAmount() == null || order.getTotalAmount().compareTo(BigDecimal.ZERO) == 0;

        boolean unitMissing = order.getUnitPrice() == null || order.getUnitPrice().compareTo(BigDecimal.ZERO) == 0;

        if (totalMissing && fee != null) order.setTotalAmount(fee);

        if (unitMissing) {

            BigDecimal price = order.getBoardType() != null && order.getBoardType() == 2 ? room.getHourlyPrice() : room.getDailyPrice();

            if (price != null) order.setUnitPrice(price);

        }

        long millis = java.time.Duration.between(order.getStartTime(), order.getEndTime()).toMillis();

        if (millis > 0) {

            if (order.getBoardType() != null && order.getBoardType() == 2) {

                long hours = millis / 3600000L + (millis % 3600000L > 0 ? 1 : 0);

                order.setHours((int) hours);

                order.setDays(0);

            } else {

                long days = millis / 86400000L;

                if (millis % 86400000L > 0) days++;

                if (days < 1) days = 1;

                order.setDays((int) days);

                order.setHours(0);

            }

        }

    }



    @Operation(summary = "删除寄养单")

    @SaCheckPermission("biz:boarding:order:remove")

    @DeleteMapping("/{id}")

    public R<Void> delete(@PathVariable Long id) {

        BoardingOrder exists = boardingService.getById(id);

        if (exists == null) throw new BusinessException("寄养单不存在");

        deptStoreScope.requireOwned(exists.getStoreId(), "该寄养单");

        boardingService.removeById(id);

        recordMapper.delete(new LambdaQueryWrapper<BoardingRecord>().eq(BoardingRecord::getBoardingId, id));

        trackMapper.delete(new LambdaQueryWrapper<BoardingTrack>().eq(BoardingTrack::getBoardingId, id));

        return R.ok();

    }



    @Operation(summary = "计算寄养费用")

    @SaCheckPermission("biz:boarding:order:query")

    @GetMapping("/calc-fee")

    public R<BigDecimal> calcFee(@RequestParam(required = false) Long roomId,

                                @RequestParam(required = false) Integer feeType,

                                @RequestParam(required = false) String startTime,

                                @RequestParam(required = false) String endTime) {

        LocalDateTime start = DateTimeUtils.parseDateTime(startTime);

        LocalDateTime end = DateTimeUtils.parseDateTime(endTime);

        BoardingRoom room = null;

        if (roomId != null) {

            room = roomMapper.selectById(roomId);

        }

        return R.ok(boardingService.calculateFee(start, end, room, feeType));

    }



    @Operation(summary = "办理入住")

    @SaCheckPermission("biz:boarding:order:add")

    @PostMapping("/{id}/check-in")

    public R<Void> checkIn(@PathVariable Long id) {

        requireOwnedOrder(id);

        boardingService.checkIn(id);

        return R.ok();

    }



    @Operation(summary = "办理离店")

    @SaCheckPermission("biz:boarding:order:checkout")

    @PostMapping("/{id}/check-out")

    public R<Void> checkOut(@PathVariable Long id, @RequestParam(required = false) BigDecimal actualAmount) {

        requireOwnedOrder(id);

        boardingService.checkOut(id, actualAmount);

        return R.ok();

    }



    @Operation(summary = "当前在养寄养单")

    @SaCheckPermission("biz:boarding:order:query")

    @GetMapping("/active")

    public R<List<BoardingOrder>> activeList() {

        LambdaQueryWrapper<BoardingOrder> wrapper = new LambdaQueryWrapper<BoardingOrder>()

                .eq(BoardingOrder::getOrderStatus, 1).orderByAsc(BoardingOrder::getStartTime);

        deptStoreScope.applyScope(wrapper, BoardingOrder::getStoreId);

        List<BoardingOrder> list = boardingService.list(wrapper);

        fillNames(list);

        return R.ok(list);

    }



    @Operation(summary = "寄养单轨迹（子项查询）")

    @SaCheckPermission("biz:boarding:order:query")

    @GetMapping("/{id}/track")

    public R<List<BoardingTrack>> trackList(@PathVariable Long id) {

        BoardingOrder order = boardingService.getById(id);

        if (order != null) deptStoreScope.requireCovered(order.getStoreId(), "该寄养单");

        List<BoardingTrack> tracks = trackMapper.selectList(new LambdaQueryWrapper<BoardingTrack>()

                .eq(BoardingTrack::getBoardingId, id)

                .orderByAsc(BoardingTrack::getTrackTime)

                .orderByAsc(BoardingTrack::getId));

        for (BoardingTrack track : tracks) {

            track.setTrackTypeName(trackTypeName(track.getTrackType()));

        }

        return R.ok(tracks);

    }



    private static String trackTypeName(Integer trackType) {

        if (trackType == null) return null;

        switch (trackType) {

            case 1: return "登记";

            case 2: return "入住";

            case 3: return "离店";

            default: return "未知";

        }

    }



    private void fillTrackTimes(List<BoardingOrder> orders) {

        if (orders == null || orders.isEmpty()) return;

        Set<Long> ids = orders.stream().map(BoardingOrder::getId).filter(Objects::nonNull).collect(Collectors.toSet());

        if (ids.isEmpty()) return;

        List<BoardingTrack> tracks = trackMapper.selectList(new LambdaQueryWrapper<BoardingTrack>()

                .in(BoardingTrack::getBoardingId, ids)

                .orderByAsc(BoardingTrack::getTrackTime)

                .orderByAsc(BoardingTrack::getId));

        Map<Long, List<BoardingTrack>> byOrder = tracks.stream()

                .collect(Collectors.groupingBy(BoardingTrack::getBoardingId));

        for (BoardingOrder order : orders) {

            List<BoardingTrack> list = byOrder.getOrDefault(order.getId(), Collections.emptyList());

            for (BoardingTrack track : list) {

                if (track.getTrackType() == null) continue;

                if (track.getTrackType() == 1 && order.getRegisterTime() == null) order.setRegisterTime(track.getTrackTime());

                if (track.getTrackType() == 2 && order.getCheckInTime() == null) order.setCheckInTime(track.getTrackTime());

                if (track.getTrackType() == 3 && order.getCheckOutTime() == null) order.setCheckOutTime(track.getTrackTime());

            }

        }

    }



    private void fillNames(List<BoardingOrder> orders) {

        if (orders == null || orders.isEmpty()) return;



        Set<Long> memberIds = orders.stream().map(BoardingOrder::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());

        Set<Long> petIds = orders.stream().map(BoardingOrder::getPetId).filter(Objects::nonNull).collect(Collectors.toSet());

        Set<Long> roomIds = orders.stream().map(BoardingOrder::getRoomId).filter(Objects::nonNull).collect(Collectors.toSet());



        Map<Long, String> memberMap = memberIds.isEmpty() ? Collections.emptyMap() :

                memberService.listByIds(memberIds).stream()

                        .collect(Collectors.toMap(Member::getId, m -> StringUtils.hasText(m.getNickname()) ? m.getNickname() : m.getRealName(), (a, b) -> a));



        Map<Long, String> petMap = petIds.isEmpty() ? Collections.emptyMap() :

                petService.listByIds(petIds).stream()

                        .collect(Collectors.toMap(Pet::getId, Pet::getName, (a, b) -> a));



        Map<Long, String> roomMap = roomIds.isEmpty() ? Collections.emptyMap() :

                roomMapper.selectBatchIds(roomIds).stream()

                        .collect(Collectors.toMap(BoardingRoom::getId, r -> StringUtils.hasText(r.getRoomName()) ? r.getRoomName() : r.getRoomNo(), (a, b) -> a));



        for (BoardingOrder o : orders) {

            if (o.getMemberId() != null) o.setMemberName(memberMap.get(o.getMemberId()));

            if (o.getPetId() != null) o.setPetName(petMap.get(o.getPetId()));

            if (o.getRoomId() != null) o.setRoomName(roomMap.get(o.getRoomId()));

        }

        fillTrackTimes(orders);

    }

}
