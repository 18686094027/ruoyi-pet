package org.dromara.biz.reminder.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.biz.common.result.PageResult;
import org.dromara.biz.common.result.R;
import org.dromara.biz.common.scope.DeptStoreScope;
import org.dromara.biz.reminder.entity.ReminderMessage;
import org.dromara.biz.reminder.entity.ReminderSetting;
import org.dromara.biz.reminder.mapper.ReminderMessageMapper;
import org.dromara.biz.reminder.mapper.ReminderSettingMapper;
import org.dromara.biz.reminder.service.ReminderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import cn.dev33.satoken.annotation.SaCheckPermission;

@Tag(name = "智能提醒管理")
@RestController
@RequestMapping("/reminder")
@RequiredArgsConstructor
public class ReminderController {

    private final ReminderService reminderService;
    private final ReminderMessageMapper messageMapper;
    private final ReminderSettingMapper settingMapper;
    private final DeptStoreScope deptStoreScope;

    @Operation(summary = "消息分页")
    @SaCheckPermission("biz:reminder:query")
    @GetMapping("/message/page")
    public R<PageResult<ReminderMessage>> messagePage(
            PageQuery pageQuery,
            @RequestParam(required = false) Integer reminderType,
            @RequestParam(required = false) Integer readStatus) {

        Page<ReminderMessage> page = pageQuery.build();
        LambdaQueryWrapper<ReminderMessage> wrapper = new LambdaQueryWrapper<>();
        if (reminderType != null) wrapper.eq(ReminderMessage::getReminderType, reminderType);
        if (readStatus != null) wrapper.eq(ReminderMessage::getReadStatus, readStatus);
        deptStoreScope.applyScope(wrapper, ReminderMessage::getStoreId);
        wrapper.orderByDesc(ReminderMessage::getCreatedAt);
        Page<ReminderMessage> result = messageMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "未读数量")
    @SaCheckPermission("biz:reminder:query")
    @GetMapping("/message/unread-count")
    public R<Map<String, Object>> unreadCount() {
        LambdaQueryWrapper<ReminderMessage> wrapper = new LambdaQueryWrapper<ReminderMessage>()
                .eq(ReminderMessage::getReadStatus, 0);
        deptStoreScope.applyScope(wrapper, ReminderMessage::getStoreId);
        long count = messageMapper.selectCount(wrapper);
        Map<String, Object> map = new HashMap<>();
        map.put("unreadCount", count);
        return R.ok(map);
    }

    @Operation(summary = "批量标记已读")
    @SaCheckPermission("biz:reminder:add")
    @PostMapping("/message/read")
    public R<Void> markRead(@RequestBody List<Long> ids) {
        for (Long id : ids) {
            ReminderMessage msg = messageMapper.selectById(id);
            if (msg != null) deptStoreScope.requireOwned(msg.getStoreId(), "该提醒消息");
            reminderService.markAsRead(id);
        }
        return R.ok();
    }

    @Operation(summary = "全部标记已读")
    @SaCheckPermission("biz:reminder:add")
    @PostMapping("/message/read-all")
    public R<Void> markAllRead() {
        LambdaQueryWrapper<ReminderMessage> wrapper = new LambdaQueryWrapper<ReminderMessage>()
                .eq(ReminderMessage::getReadStatus, 0);
        deptStoreScope.applyScope(wrapper, ReminderMessage::getStoreId);
        List<ReminderMessage> list = messageMapper.selectList(wrapper);
        for (ReminderMessage m : list) reminderService.markAsRead(m.getId());
        return R.ok();
    }

    @Operation(summary = "删除消息")
    @SaCheckPermission("biz:reminder:remove")
    @DeleteMapping("/message/{id}")
    public R<Void> deleteMessage(@PathVariable Long id) {
        ReminderMessage exists = messageMapper.selectById(id);
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该提醒消息");
        messageMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "提醒设置-分页")
    @SaCheckPermission("biz:reminder:query")
    @GetMapping("/setting/page")
    public R<PageResult<ReminderSetting>> settingPage(
            PageQuery pageQuery,
            @RequestParam(required = false) Integer reminderType) {
        Page<ReminderSetting> page = pageQuery.build();
        LambdaQueryWrapper<ReminderSetting> wrapper = new LambdaQueryWrapper<>();
        if (reminderType != null) wrapper.eq(ReminderSetting::getReminderType, reminderType);
        deptStoreScope.applyScope(wrapper, ReminderSetting::getStoreId);
        wrapper.orderByDesc(ReminderSetting::getCreatedAt);
        Page<ReminderSetting> result = settingMapper.selectPage(page, wrapper);
        return R.ok(PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize()));
    }

    @Operation(summary = "提醒设置-列表")
    @SaCheckPermission("biz:reminder:query")
    @GetMapping("/setting/list")
    public R<List<ReminderSetting>> settingList() {
        LambdaQueryWrapper<ReminderSetting> wrapper = new LambdaQueryWrapper<>();
        deptStoreScope.applyScope(wrapper, ReminderSetting::getStoreId);
        return R.ok(settingMapper.selectList(wrapper));
    }

    @Operation(summary = "新增提醒设置")
    @SaCheckPermission("biz:reminder:add")
    @PostMapping("/setting")
    public R<Void> saveSetting(@RequestBody ReminderSetting setting) {
        if (setting.getEnabled() == null) setting.setEnabled(1);
        setting.setStoreId(deptStoreScope.resolveStoreId(setting.getStoreId()));
        settingMapper.insert(setting);
        return R.ok();
    }

    @Operation(summary = "更新提醒设置")
    @SaCheckPermission("biz:reminder:edit")
    @PutMapping("/setting")
    public R<Void> updateSetting(@RequestBody ReminderSetting setting) {
        ReminderSetting exists = settingMapper.selectById(setting.getId());
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该提醒设置");
        if (setting.getStoreId() != null) deptStoreScope.requireOwned(setting.getStoreId(), "目标店铺");
        settingMapper.updateById(setting);
        return R.ok();
    }

    @Operation(summary = "删除提醒设置")
    @SaCheckPermission("biz:reminder:remove")
    @DeleteMapping("/setting/{id}")
    public R<Void> deleteSetting(@PathVariable Long id) {
        ReminderSetting exists = settingMapper.selectById(id);
        if (exists != null) deptStoreScope.requireOwned(exists.getStoreId(), "该提醒设置");
        settingMapper.deleteById(id);
        return R.ok();
    }

    @Operation(summary = "手动触发提醒检查")
    @SaCheckPermission("biz:reminder:add")
    @PostMapping("/trigger/{type}")
    public R<Void> trigger(@PathVariable String type) {
        reminderService.checkAndGenerateReminders();
        return R.ok();
    }
}
