package org.dromara.biz.boarding.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.boarding.entity.BoardingRoom;
import org.dromara.biz.boarding.mapper.BoardingRoomMapper;
import org.dromara.biz.common.entity.SysStore;
import org.dromara.biz.common.exception.BusinessException;
import org.dromara.biz.common.mapper.SysStoreMapper;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.common.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Slf4j
@Tag(name = "寄养房间管理")
@RestController
@RequestMapping("/boarding/room")
@RequiredArgsConstructor
public class BoardingRoomController {

    private static final Map<Integer, String> ROOM_TYPE_NAMES = new HashMap<>();
    private static final Map<Integer, String> PET_TYPE_NAMES = new HashMap<>();
    private static final Map<Integer, String> STATUS_NAMES = new HashMap<>();

    static {
        ROOM_TYPE_NAMES.put(1, "标准间");
        ROOM_TYPE_NAMES.put(2, "豪华间");
        ROOM_TYPE_NAMES.put(3, "套房");
        PET_TYPE_NAMES.put(1, "猫");
        PET_TYPE_NAMES.put(2, "狗");
        PET_TYPE_NAMES.put(3, "通用");
        STATUS_NAMES.put(0, "空闲");
        STATUS_NAMES.put(1, "使用中");
        STATUS_NAMES.put(2, "维护中");
    }

    private final BoardingRoomMapper roomMapper;
    private final SysStoreMapper storeMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "分页查询寄养房间")
    @SaCheckPermission("biz:boarding:room:query")
    @GetMapping("/page")
    public R<PageResult<BoardingRoom>> page(
            PageQuery pageQuery,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer roomType,
            @RequestParam(required = false) Integer petType,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long storeId) {

        Page<BoardingRoom> page = pageQuery.build();
        LambdaQueryWrapper<BoardingRoom> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) wrapper.and(w -> w.like(BoardingRoom::getRoomNo, keyword).or().like(BoardingRoom::getRoomName, keyword));
        if (roomType != null) wrapper.eq(BoardingRoom::getRoomType, roomType);
        if (petType != null) wrapper.eq(BoardingRoom::getPetType, petType);
        if (status != null) wrapper.eq(BoardingRoom::getStatus, status);
        if (storeId != null) wrapper.eq(BoardingRoom::getStoreId, storeId);
        deptStoreScope.applyScope(wrapper, BoardingRoom::getStoreId);
        wrapper.orderByAsc(BoardingRoom::getRoomNo);

        Page<BoardingRoom> result = roomMapper.selectPage(page, wrapper);
        fillDisplayNames(result.getRecords());
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "列表（下拉选择）")
    @SaCheckPermission("biz:boarding:room:query")
    @GetMapping("/list")
    public R<List<BoardingRoom>> list(@RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<BoardingRoom> wrapper = new LambdaQueryWrapper<>();
        if (status != null) wrapper.eq(BoardingRoom::getStatus, status);
        deptStoreScope.applyScope(wrapper, BoardingRoom::getStoreId);
        wrapper.orderByAsc(BoardingRoom::getRoomNo);
        List<BoardingRoom> rooms = roomMapper.selectList(wrapper);
        fillDisplayNames(rooms);
        return R.ok(rooms);
    }

    @Operation(summary = "详情")
    @SaCheckPermission("biz:boarding:room:query")
    @GetMapping("/{id}")
    public R<BoardingRoom> getById(@PathVariable Long id) {
        BoardingRoom room = roomMapper.selectById(id);
        if (room != null) {
            deptStoreScope.requireCovered(room.getStoreId(), "该房间");
            fillDisplayNames(List.of(room));
        }
        return R.ok(room);
    }

    @Operation(summary = "新增")
    @SaCheckPermission("biz:boarding:room:add")
    @PostMapping
    public R<Void> save(@RequestBody BoardingRoom room) {
        if (!StringUtils.hasText(room.getRoomNo())) throw new BusinessException("房间编号不能为空");
        if (!StringUtils.hasText(room.getRoomName())) throw new BusinessException("房间名称不能为空");
        if (room.getRoomType() == null) throw new BusinessException("房间类型不能为空");
        room.setStoreId(deptStoreScope.resolveStoreId(room.getStoreId()));
        if (room.getStatus() == null) room.setStatus(0);
        log.info("新增寄养房间入参: {}", room);
        roomMapper.insert(room);
        return R.ok();
    }

    @Operation(summary = "更新")
    @SaCheckPermission("biz:boarding:room:edit")
    @PutMapping
    public R<Void> update(@RequestBody BoardingRoom room) {
        log.info("更新寄养房间入参: {}", room);
        BoardingRoom exists = roomMapper.selectById(room.getId());
        if (exists == null) throw new BusinessException("房间不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该房间");
        if (room.getStoreId() != null) deptStoreScope.requireOwned(room.getStoreId(), "目标店铺");
        roomMapper.updateById(room);
        return R.ok();
    }

    @Operation(summary = "删除")
    @SaCheckPermission("biz:boarding:room:remove")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        BoardingRoom exists = roomMapper.selectById(id);
        if (exists == null) throw new BusinessException("房间不存在");
        deptStoreScope.requireOwned(exists.getStoreId(), "该房间");
        roomMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "房间入住率统计")
    @SaCheckPermission("biz:boarding:room:query")
    @GetMapping("/occupancy")
    public R<Map<String, Object>> occupancy(@RequestParam(required = false) Long storeId) {
        Map<String, Object> result = new HashMap<>();
        LambdaQueryWrapper<BoardingRoom> roomWrapper = new LambdaQueryWrapper<>();
        if (storeId != null) roomWrapper.eq(BoardingRoom::getStoreId, storeId);
        deptStoreScope.applyScope(roomWrapper, BoardingRoom::getStoreId);
        long total = roomMapper.selectCount(roomWrapper);
        LambdaQueryWrapper<BoardingRoom> availableWrapper = new LambdaQueryWrapper<BoardingRoom>()
                .eq(storeId != null, BoardingRoom::getStoreId, storeId)
                .eq(BoardingRoom::getStatus, 0);
        deptStoreScope.applyScope(availableWrapper, BoardingRoom::getStoreId);
        long available = roomMapper.selectCount(availableWrapper);
        LambdaQueryWrapper<BoardingRoom> occupiedWrapper = new LambdaQueryWrapper<BoardingRoom>()
                .eq(storeId != null, BoardingRoom::getStoreId, storeId)
                .eq(BoardingRoom::getStatus, 1);
        deptStoreScope.applyScope(occupiedWrapper, BoardingRoom::getStoreId);
        long occupied = roomMapper.selectCount(occupiedWrapper);
        result.put("totalRooms", total);
        result.put("available", available);
        result.put("occupied", occupied);
        return R.ok(result);
    }

    private void fillDisplayNames(List<BoardingRoom> rooms) {
        if (rooms == null || rooms.isEmpty()) return;
        Set<Long> storeIds = rooms.stream()
                .map(BoardingRoom::getStoreId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> storeNames = new HashMap<>();
        if (!storeIds.isEmpty()) {
            List<SysStore> stores = storeMapper.selectList(new LambdaQueryWrapper<SysStore>().in(SysStore::getId, storeIds));
            for (SysStore store : stores) {
                storeNames.put(store.getId(), store.getStoreName());
            }
        }
        for (BoardingRoom room : rooms) {
            room.setStoreName(storeNames.get(room.getStoreId()));
            room.setRoomTypeName(dictName(ROOM_TYPE_NAMES, room.getRoomType()));
            room.setPetTypeName(dictName(PET_TYPE_NAMES, room.getPetType()));
            room.setStatusName(dictName(STATUS_NAMES, room.getStatus()));
        }
    }

    private static String dictName(Map<Integer, String> dict, Integer code) {
        return code == null ? null : dict.get(code);
    }
}
